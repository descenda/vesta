// JNI bridge that runs user-created canvas widgets in a sandboxed Luau VM.
//
// This file is original vesta code. The Luau compiler/VM itself is built
// unmodified from miscDONTincludeinbuild/luau-0.751.

#include <jni.h>

#include "lua.h"
#include "lualib.h"
#include "luacode.h"

#include <algorithm>
#include <chrono>
#include <cmath>
#include <cstdint>
#include <cstdio>
#include <cstdlib>
#include <cstring>
#include <limits>
#include <memory>
#include <string>
#include <utility>
#include <vector>

namespace {

using Clock = std::chrono::steady_clock;

constexpr size_t kMemoryLimitBytes = 2 * 1024 * 1024;
constexpr size_t kMaxCommands = 2000;
constexpr size_t kMaxStateKeys = 64;
constexpr size_t kMaxStateKeyBytes = 64;
constexpr size_t kMaxStateValueBytes = 256;
constexpr size_t kMaxTextBytes = 1000;
constexpr size_t kMaxColorBytes = 32;
constexpr int kLoadTimeoutMs = 400;
constexpr int kRenderTimeoutMs = 50;

struct LuaMemory {
    size_t used = 0;
    size_t limit = kMemoryLimitBytes;
};

struct InterruptState {
    Clock::time_point deadline{};
    bool active = false;
    bool timedOut = false;
};

struct WidgetState {
    LuaMemory memory;
    InterruptState interrupt;
    lua_State* L = nullptr;
    int chunkRef = LUA_NOREF;
};

struct DrawCommand {
    const char* op = "rect";
    float x = 0;
    float y = 0;
    float w = 0;
    float h = 0;
    float radius = 0;
    float r = 0;
    float x2 = 0;
    float y2 = 0;
    float start = 0;
    float sweep = 0;
    float width = 1;
    float size = 14;
    std::string color = "#000000";
    std::string text;
    std::string align = "left";
};

struct RenderContext {
    float width = 0;
    float height = 0;
    bool animated = false;
    std::vector<DrawCommand> commands;
    std::string error;
};

// ---------------------------------------------------------------------------
// JNI string conversion (UTF-16 <-> UTF-8, including supplementary chars)

void appendUtf8(std::string& out, uint32_t cp) {
    if (cp <= 0x7F) {
        out.push_back(static_cast<char>(cp));
    } else if (cp <= 0x7FF) {
        out.push_back(static_cast<char>(0xC0 | (cp >> 6)));
        out.push_back(static_cast<char>(0x80 | (cp & 0x3F)));
    } else if (cp <= 0xFFFF) {
        out.push_back(static_cast<char>(0xE0 | (cp >> 12)));
        out.push_back(static_cast<char>(0x80 | ((cp >> 6) & 0x3F)));
        out.push_back(static_cast<char>(0x80 | (cp & 0x3F)));
    } else if (cp <= 0x10FFFF) {
        out.push_back(static_cast<char>(0xF0 | (cp >> 18)));
        out.push_back(static_cast<char>(0x80 | ((cp >> 12) & 0x3F)));
        out.push_back(static_cast<char>(0x80 | ((cp >> 6) & 0x3F)));
        out.push_back(static_cast<char>(0x80 | (cp & 0x3F)));
    } else {
        appendUtf8(out, 0xFFFD);
    }
}

std::string jstringToUtf8(JNIEnv* env, jstring value) {
    if (!value) return {};
    const jsize length = env->GetStringLength(value);
    const jchar* chars = env->GetStringChars(value, nullptr);
    if (!chars) return {};
    std::string result;
    result.reserve(static_cast<size_t>(length) * 2);
    for (jsize i = 0; i < length; ++i) {
        uint32_t cp = chars[i];
        if (cp >= 0xD800 && cp <= 0xDBFF && i + 1 < length) {
            const uint32_t low = chars[i + 1];
            if (low >= 0xDC00 && low <= 0xDFFF) {
                cp = 0x10000 + ((cp - 0xD800) << 10) + (low - 0xDC00);
                ++i;
            } else {
                cp = 0xFFFD;
            }
        } else if (cp >= 0xDC00 && cp <= 0xDFFF) {
            cp = 0xFFFD;
        }
        appendUtf8(result, cp);
    }
    env->ReleaseStringChars(value, chars);
    return result;
}

jstring utf8ToJstring(JNIEnv* env, const std::string& value) {
    std::vector<jchar> utf16;
    utf16.reserve(value.size());
    size_t i = 0;
    while (i < value.size()) {
        const unsigned char c = static_cast<unsigned char>(value[i]);
        uint32_t cp = 0xFFFD;
        size_t extra = 0;
        if (c < 0x80) {
            cp = c;
        } else if ((c & 0xE0) == 0xC0) {
            cp = c & 0x1F;
            extra = 1;
        } else if ((c & 0xF0) == 0xE0) {
            cp = c & 0x0F;
            extra = 2;
        } else if ((c & 0xF8) == 0xF0) {
            cp = c & 0x07;
            extra = 3;
        }
        bool valid = (extra > 0 || c < 0x80) && i + extra < value.size();
        if (valid) {
            for (size_t k = 1; k <= extra; ++k) {
                const unsigned char cc = static_cast<unsigned char>(value[i + k]);
                if ((cc & 0xC0) != 0x80) {
                    valid = false;
                    break;
                }
                cp = (cp << 6) | (cc & 0x3F);
            }
        }
        if (!valid || cp > 0x10FFFF || (cp >= 0xD800 && cp <= 0xDFFF)) {
            cp = 0xFFFD;
            i = std::min(value.size(), i + 1);
        } else {
            i += extra + 1;
        }
        if (cp <= 0xFFFF) {
            utf16.push_back(static_cast<jchar>(cp));
        } else {
            cp -= 0x10000;
            utf16.push_back(static_cast<jchar>(0xD800 + (cp >> 10)));
            utf16.push_back(static_cast<jchar>(0xDC00 + (cp & 0x3FF)));
        }
    }
    return env->NewString(utf16.data(), static_cast<jsize>(utf16.size()));
}

// ---------------------------------------------------------------------------
// Limited Lua allocator

void* limitedAlloc(void* ud, void* ptr, size_t osize, size_t nsize) {
    auto* memory = static_cast<LuaMemory*>(ud);
    if (!memory) return nullptr;
    if (nsize == 0) {
        if (ptr) {
            memory->used = osize >= memory->used ? 0 : memory->used - osize;
            std::free(ptr);
        }
        return nullptr;
    }
    if (!ptr) {
        if (nsize > memory->limit || memory->used > memory->limit - nsize) {
            return nullptr;
        }
        void* result = std::malloc(nsize);
        if (!result) return nullptr;
        memory->used += nsize;
        return result;
    }
    const size_t oldSize = osize;
    if (nsize > oldSize) {
        const size_t delta = nsize - oldSize;
        if (delta > memory->limit || memory->used > memory->limit - delta) {
            return nullptr;
        }
    }
    void* result = std::realloc(ptr, nsize);
    if (!result) return nullptr;
    if (nsize >= oldSize) {
        memory->used += nsize - oldSize;
    } else {
        const size_t delta = oldSize - nsize;
        memory->used = delta >= memory->used ? 0 : memory->used - delta;
    }
    return result;
}

// ---------------------------------------------------------------------------
// Interrupt/deadline enforcement

void interruptCallback(lua_State* L, int gc) {
    if (gc >= 0) return;
    auto* interrupt = static_cast<InterruptState*>(lua_callbacks(L)->userdata);
    if (!interrupt || !interrupt->active) return;
    if (Clock::now() > interrupt->deadline) {
        interrupt->timedOut = true;
        luaL_error(L, "Widget exceeded its time limit.");
    }
}

struct DeadlineGuard {
    InterruptState& interrupt;
    DeadlineGuard(InterruptState& interrupt, int milliseconds)
        : interrupt(interrupt) {
        interrupt.deadline = Clock::now() + std::chrono::milliseconds(milliseconds);
        interrupt.active = true;
    }
    ~DeadlineGuard() { interrupt.active = false; }
};

// ---------------------------------------------------------------------------
// Small JSON helpers

void appendJsonString(std::string& out, const char* data, size_t len) {
    out.push_back('"');
    for (size_t i = 0; i < len; ++i) {
        const unsigned char c = static_cast<unsigned char>(data[i]);
        switch (c) {
            case '"': out += "\\\""; break;
            case '\\': out += "\\\\"; break;
            case '\b': out += "\\b"; break;
            case '\f': out += "\\f"; break;
            case '\n': out += "\\n"; break;
            case '\r': out += "\\r"; break;
            case '\t': out += "\\t"; break;
            default:
                if (c < 0x20) {
                    char buf[8];
                    std::snprintf(buf, sizeof(buf), "\\u%04x", static_cast<unsigned>(c));
                    out += buf;
                } else {
                    out.push_back(static_cast<char>(c));
                }
        }
    }
    out.push_back('"');
}

size_t utf8SafePrefix(const char* data, size_t len, size_t maxBytes) {
    if (len <= maxBytes) return len;
    size_t n = maxBytes;
    while (n > 0 && (static_cast<unsigned char>(data[n]) & 0xC0) == 0x80) --n;
    return n;
}

std::string formatNumber(double value, int precision = 15) {
    if (!std::isfinite(value)) return "0";
    char buffer[64];
    std::snprintf(buffer, sizeof(buffer), "%.*g", precision, value);
    return buffer;
}

std::string formatCoord(double value) {
    if (!std::isfinite(value)) return "0";
    if (value > 1e9) value = 1e9;
    if (value < -1e9) value = -1e9;
    char buffer[64];
    std::snprintf(buffer, sizeof(buffer), "%.3f", value);
    return buffer;
}

class JsonParser {
public:
    explicit JsonParser(const std::string& text) : s_(text) {}

    bool parseState(lua_State* L, int tableIndex) {
        skipWs();
        if (!consume('{')) return false;
        skipWs();
        if (peek() == '}') {
            ++pos_;
            return true;
        }
        int count = 0;
        while (pos_ < s_.size() && count < static_cast<int>(kMaxStateKeys * 2)) {
            skipWs();
            std::string key;
            if (!parseString(key)) return false;
            skipWs();
            if (!consume(':')) return false;
            skipWs();
            if (key.empty() || key.size() > kMaxStateKeyBytes) {
                if (!skipValue(0)) return false;
            } else {
                if (!pushValue(L, 0)) return false;
                if (lua_isnil(L, -1)) {
                    lua_pop(L, 1);
                } else {
                    lua_pushlstring(L, key.data(), key.size());
                    lua_pushvalue(L, -2);
                    lua_remove(L, -3);
                    lua_settable(L, tableIndex);
                    ++count;
                }
            }
            skipWs();
            if (consume(',')) continue;
            if (consume('}')) return true;
            return false;
        }
        return pos_ < s_.size() && consume('}');
    }

private:
    const std::string& s_;
    size_t pos_ = 0;

    void skipWs() {
        while (pos_ < s_.size()) {
            const char c = s_[pos_];
            if (c == ' ' || c == '\t' || c == '\n' || c == '\r') ++pos_;
            else break;
        }
    }

    char peek() const { return pos_ < s_.size() ? s_[pos_] : '\0'; }

    bool consume(char c) {
        if (pos_ < s_.size() && s_[pos_] == c) {
            ++pos_;
            return true;
        }
        return false;
    }

    static int hexDigit(char c) {
        if (c >= '0' && c <= '9') return c - '0';
        if (c >= 'a' && c <= 'f') return c - 'a' + 10;
        if (c >= 'A' && c <= 'F') return c - 'A' + 10;
        return -1;
    }

    bool parseHex4(uint32_t& out) {
        if (pos_ + 4 > s_.size()) return false;
        uint32_t value = 0;
        for (int i = 0; i < 4; ++i) {
            const int d = hexDigit(s_[pos_++]);
            if (d < 0) return false;
            value = (value << 4) | static_cast<uint32_t>(d);
        }
        out = value;
        return true;
    }

    bool parseString(std::string& out) {
        if (!consume('"')) return false;
        out.clear();
        while (pos_ < s_.size()) {
            const unsigned char c = static_cast<unsigned char>(s_[pos_++]);
            if (c == '"') return true;
            if (c == '\\') {
                if (pos_ >= s_.size()) return false;
                const char esc = s_[pos_++];
                switch (esc) {
                    case '"': out.push_back('"'); break;
                    case '\\': out.push_back('\\'); break;
                    case '/': out.push_back('/'); break;
                    case 'b': out.push_back('\b'); break;
                    case 'f': out.push_back('\f'); break;
                    case 'n': out.push_back('\n'); break;
                    case 'r': out.push_back('\r'); break;
                    case 't': out.push_back('\t'); break;
                    case 'u': {
                        uint32_t cp = 0;
                        if (!parseHex4(cp)) return false;
                        if (cp >= 0xD800 && cp <= 0xDBFF) {
                            if (pos_ + 2 <= s_.size() && s_[pos_] == '\\' && s_[pos_ + 1] == 'u') {
                                pos_ += 2;
                                uint32_t low = 0;
                                if (!parseHex4(low)) return false;
                                if (low >= 0xDC00 && low <= 0xDFFF) {
                                    cp = 0x10000 + ((cp - 0xD800) << 10) + (low - 0xDC00);
                                } else {
                                    cp = 0xFFFD;
                                }
                            } else {
                                cp = 0xFFFD;
                            }
                        } else if (cp >= 0xDC00 && cp <= 0xDFFF) {
                            cp = 0xFFFD;
                        }
                        appendUtf8(out, cp);
                        break;
                    }
                    default:
                        return false;
                }
            } else {
                out.push_back(static_cast<char>(c));
            }
        }
        return false;
    }

    bool skipValue(int depth) {
        if (depth > 12) return false;
        skipWs();
        const char c = peek();
        if (c == '"') {
            std::string ignored;
            return parseString(ignored);
        }
        if (c == '{' || c == '[') {
            const char open = c;
            const char close = c == '{' ? '}' : ']';
            ++pos_;
            skipWs();
            if (consume(close)) return true;
            while (pos_ < s_.size()) {
                if (open == '{') {
                    skipWs();
                    std::string key;
                    if (!parseString(key)) return false;
                    skipWs();
                    if (!consume(':')) return false;
                }
                if (!skipValue(depth + 1)) return false;
                skipWs();
                if (consume(',')) continue;
                if (consume(close)) return true;
                return false;
            }
            return false;
        }
        if (s_.compare(pos_, 4, "true") == 0) { pos_ += 4; return true; }
        if (s_.compare(pos_, 5, "false") == 0) { pos_ += 5; return true; }
        if (s_.compare(pos_, 4, "null") == 0) { pos_ += 4; return true; }
        // number
        const size_t start = pos_;
        if (pos_ < s_.size() && (s_[pos_] == '-' || s_[pos_] == '+')) ++pos_;
        while (pos_ < s_.size()) {
            const char nc = s_[pos_];
            if ((nc >= '0' && nc <= '9') || nc == '.' || nc == 'e' || nc == 'E' ||
                nc == '+' || nc == '-') {
                ++pos_;
            } else {
                break;
            }
        }
        return pos_ > start;
    }

    bool pushValue(lua_State* L, int depth) {
        if (depth > 3) return false;
        skipWs();
        const char c = peek();
        if (c == '"') {
            std::string value;
            if (!parseString(value)) return false;
            lua_pushlstring(L, value.data(), value.size());
            return true;
        }
        if (s_.compare(pos_, 4, "true") == 0) {
            pos_ += 4;
            lua_pushboolean(L, 1);
            return true;
        }
        if (s_.compare(pos_, 5, "false") == 0) {
            pos_ += 5;
            lua_pushboolean(L, 0);
            return true;
        }
        if (s_.compare(pos_, 4, "null") == 0) {
            pos_ += 4;
            lua_pushnil(L);
            return true;
        }
        if (c == '{' || c == '[') {
            // Widget state is flat; ignore nested containers.
            if (!skipValue(depth)) return false;
            lua_pushnil(L);
            return true;
        }
        const size_t start = pos_;
        if (pos_ < s_.size() && (s_[pos_] == '-' || s_[pos_] == '+')) ++pos_;
        while (pos_ < s_.size()) {
            const char nc = s_[pos_];
            if ((nc >= '0' && nc <= '9') || nc == '.' || nc == 'e' || nc == 'E' ||
                nc == '+' || nc == '-') {
                ++pos_;
            } else {
                break;
            }
        }
        if (pos_ == start) return false;
        const std::string token = s_.substr(start, pos_ - start);
        char* end = nullptr;
        const double number = std::strtod(token.c_str(), &end);
        if (!end || end == token.c_str()) return false;
        lua_pushnumber(L, std::isfinite(number) ? number : 0.0);
        return true;
    }
};

bool pushStateTable(lua_State* L, const std::string& stateJson) {
    lua_newtable(L);
    const int tableIndex = lua_gettop(L);
    if (stateJson.empty()) return true;
    JsonParser parser(stateJson);
    return parser.parseState(L, tableIndex);
}

std::string serializeState(lua_State* L, int ctxIndex) {
    std::vector<std::pair<std::string, std::string>> entries;
    lua_getfield(L, ctxIndex, "state");
    if (lua_istable(L, -1)) {
        const int tableIndex = lua_gettop(L);
        lua_pushnil(L);
        while (lua_next(L, tableIndex) != 0) {
            if (lua_type(L, -2) == LUA_TSTRING) {
                size_t keyLen = 0;
                const char* key = lua_tolstring(L, -2, &keyLen);
                if (key && keyLen > 0 && keyLen <= kMaxStateKeyBytes &&
                    entries.size() < kMaxStateKeys) {
                    std::string jsonKey;
                    appendJsonString(jsonKey, key, keyLen);
                    std::string jsonValue;
                    const int valueType = lua_type(L, -1);
                    if (valueType == LUA_TBOOLEAN) {
                        jsonValue = lua_toboolean(L, -1) ? "true" : "false";
                    } else if (valueType == LUA_TNUMBER) {
                        const double number = lua_tonumber(L, -1);
                        if (std::isfinite(number)) {
                            jsonValue = formatNumber(number);
                        }
                    } else if (valueType == LUA_TSTRING) {
                        size_t valueLen = 0;
                        const char* value = lua_tolstring(L, -1, &valueLen);
                        if (value) {
                            const size_t safeLen = utf8SafePrefix(
                                value, valueLen, kMaxStateValueBytes
                            );
                            appendJsonString(jsonValue, value, safeLen);
                        }
                    }
                    if (!jsonValue.empty()) {
                        entries.emplace_back(std::move(jsonKey), std::move(jsonValue));
                    }
                }
            }
            lua_pop(L, 1);
        }
    }
    lua_pop(L, 1);

    std::sort(entries.begin(), entries.end(),
        [](const auto& a, const auto& b) { return a.first < b.first; });

    std::string result = "{";
    for (size_t i = 0; i < entries.size(); ++i) {
        if (i > 0) result.push_back(',');
        result += entries[i].first;
        result.push_back(':');
        result += entries[i].second;
    }
    result.push_back('}');
    return result;
}

// ---------------------------------------------------------------------------
// Canvas drawing primitives exposed to widgets as ctx.rect(...), etc.

RenderContext* renderContext(lua_State* L) {
    return static_cast<RenderContext*>(lua_touserdata(L, lua_upvalueindex(1)));
}

double numberArg(lua_State* L, int index, double fallback, double minimum = -1e6, double maximum = 1e6) {
    double value = fallback;
    if (lua_type(L, index) == LUA_TNUMBER) {
        value = lua_tonumber(L, index);
        if (!std::isfinite(value)) value = fallback;
    }
    return std::clamp(value, minimum, maximum);
}

std::string colorArg(lua_State* L, int index, const char* fallback) {
    if (lua_type(L, index) == LUA_TSTRING) {
        size_t len = 0;
        const char* value = lua_tolstring(L, index, &len);
        if (value && len > 0) {
            return std::string(value, std::min(len, kMaxColorBytes));
        }
    }
    return fallback;
}

std::string stringArg(lua_State* L, int index, const char* fallback, size_t maxBytes) {
    if (lua_type(L, index) == LUA_TSTRING) {
        size_t len = 0;
        const char* value = lua_tolstring(L, index, &len);
        if (value) {
            return std::string(value, utf8SafePrefix(value, len, maxBytes));
        }
    }
    return fallback;
}

DrawCommand* beginCommand(lua_State* L, RenderContext* rc, const char* op) {
    if (!rc) return nullptr;
    if (rc->commands.size() >= kMaxCommands) {
        rc->error = "Widget drew too many shapes.";
        luaL_error(L, "Widget drew too many shapes.");
        return nullptr;
    }
    rc->commands.emplace_back();
    DrawCommand& command = rc->commands.back();
    command.op = op;
    return &command;
}

int l_rect(lua_State* L) {
    RenderContext* rc = renderContext(L);
    DrawCommand* command = beginCommand(L, rc, "rect");
    if (!command) return 0;
    command->x = static_cast<float>(numberArg(L, 1, 0, -10000, 10000));
    command->y = static_cast<float>(numberArg(L, 2, 0, -10000, 10000));
    command->w = static_cast<float>(numberArg(L, 3, 0, 0, 10000));
    command->h = static_cast<float>(numberArg(L, 4, 0, 0, 10000));
    command->color = colorArg(L, 5, "#000000");
    command->radius = static_cast<float>(numberArg(L, 6, 0, 0, 5000));
    return 0;
}

int l_circle(lua_State* L) {
    RenderContext* rc = renderContext(L);
    DrawCommand* command = beginCommand(L, rc, "circle");
    if (!command) return 0;
    command->x = static_cast<float>(numberArg(L, 1, 0, -10000, 10000));
    command->y = static_cast<float>(numberArg(L, 2, 0, -10000, 10000));
    command->r = static_cast<float>(numberArg(L, 3, 0, 0, 10000));
    command->color = colorArg(L, 4, "#000000");
    return 0;
}

int l_line(lua_State* L) {
    RenderContext* rc = renderContext(L);
    DrawCommand* command = beginCommand(L, rc, "line");
    if (!command) return 0;
    command->x = static_cast<float>(numberArg(L, 1, 0, -10000, 10000));
    command->y = static_cast<float>(numberArg(L, 2, 0, -10000, 10000));
    command->x2 = static_cast<float>(numberArg(L, 3, 0, -10000, 10000));
    command->y2 = static_cast<float>(numberArg(L, 4, 0, -10000, 10000));
    command->width = static_cast<float>(numberArg(L, 5, 1, 0, 500));
    command->color = colorArg(L, 6, "#000000");
    return 0;
}

int l_arc(lua_State* L) {
    RenderContext* rc = renderContext(L);
    DrawCommand* command = beginCommand(L, rc, "arc");
    if (!command) return 0;
    command->x = static_cast<float>(numberArg(L, 1, 0, -10000, 10000));
    command->y = static_cast<float>(numberArg(L, 2, 0, -10000, 10000));
    command->r = static_cast<float>(numberArg(L, 3, 0, 0, 10000));
    command->start = static_cast<float>(numberArg(L, 4, 0, -36000, 36000));
    command->sweep = static_cast<float>(numberArg(L, 5, 360, -36000, 36000));
    command->color = colorArg(L, 6, "#000000");
    command->width = static_cast<float>(numberArg(L, 7, 2, 0, 500));
    return 0;
}

int l_text(lua_State* L) {
    RenderContext* rc = renderContext(L);
    DrawCommand* command = beginCommand(L, rc, "text");
    if (!command) return 0;
    command->x = static_cast<float>(numberArg(L, 1, 0, -10000, 10000));
    command->y = static_cast<float>(numberArg(L, 2, 0, -10000, 10000));
    command->text = stringArg(L, 3, "", kMaxTextBytes);
    command->size = static_cast<float>(numberArg(L, 4, 14, 4, 300));
    command->color = colorArg(L, 5, "#000000");
    std::string align = stringArg(L, 6, "left", 8);
    if (align != "center" && align != "right") align = "left";
    command->align = align;
    return 0;
}

int l_animate(lua_State* L) {
    RenderContext* rc = renderContext(L);
    if (rc) rc->animated = true;
    return 0;
}

// ---------------------------------------------------------------------------
// Output JSON

void appendCommandJson(std::string& out, const DrawCommand& c) {
    out += "{\"op\":";
    appendJsonString(out, c.op, std::strlen(c.op));
    out += ",\"x\":" + formatCoord(c.x);
    out += ",\"y\":" + formatCoord(c.y);
    out += ",\"color\":";
    appendJsonString(out, c.color.data(), c.color.size());
    const std::string op = c.op;
    if (op == "rect") {
        out += ",\"w\":" + formatCoord(c.w);
        out += ",\"h\":" + formatCoord(c.h);
        out += ",\"radius\":" + formatCoord(c.radius);
    } else if (op == "circle") {
        out += ",\"r\":" + formatCoord(c.r);
    } else if (op == "line") {
        out += ",\"x2\":" + formatCoord(c.x2);
        out += ",\"y2\":" + formatCoord(c.y2);
        out += ",\"width\":" + formatCoord(c.width);
    } else if (op == "arc") {
        out += ",\"r\":" + formatCoord(c.r);
        out += ",\"start\":" + formatCoord(c.start);
        out += ",\"sweep\":" + formatCoord(c.sweep);
        out += ",\"width\":" + formatCoord(c.width);
    } else if (op == "text") {
        out += ",\"text\":";
        appendJsonString(out, c.text.data(), c.text.size());
        out += ",\"size\":" + formatCoord(c.size);
        out += ",\"align\":";
        appendJsonString(out, c.align.data(), c.align.size());
    }
    out.push_back('}');
}

std::string makeOutputJson(
    bool ok,
    const std::string& error,
    const std::vector<DrawCommand>& commands,
    const std::string& stateJson,
    bool animated
) {
    std::string out;
    out.reserve(256 + commands.size() * 96 + stateJson.size());
    out += ok ? "{\"ok\":true" : "{\"ok\":false";
    out += ",\"error\":";
    if (error.empty()) out += "null";
    else appendJsonString(out, error.data(), error.size());
    out += ",\"commands\":[";
    if (ok) {
        for (size_t i = 0; i < commands.size(); ++i) {
            if (i > 0) out.push_back(',');
            appendCommandJson(out, commands[i]);
        }
    }
    out += "],\"stateJson\":";
    appendJsonString(out, stateJson.data(), stateJson.size());
    out += ",\"animated\":";
    out += animated ? "true" : "false";
    out.push_back('}');
    return out;
}

std::string readLuaError(lua_State* L) {
    if (lua_type(L, -1) == LUA_TSTRING) {
        size_t len = 0;
        const char* text = lua_tolstring(L, -1, &len);
        if (text) {
            std::string message(text, std::min(len, static_cast<size_t>(1024)));
            // Strip the internal chunk prefix if present.
            const std::string prefix = "widget:";
            const size_t pos = message.find(prefix);
            if (pos != std::string::npos && pos <= 2) {
                message = message.substr(pos + prefix.size());
            }
            return message.empty() ? "Widget script failed." : message;
        }
    }
    return "Widget script failed.";
}

// ---------------------------------------------------------------------------
// Loading a script

void clearChunk(WidgetState* state) {
    if (state && state->L && state->chunkRef != LUA_NOREF) {
        lua_unref(state->L, state->chunkRef);
        state->chunkRef = LUA_NOREF;
    }
}

std::string loadScript(WidgetState* state, const std::string& source) {
    lua_State* L = state->L;
    clearChunk(state);
    const int baseTop = lua_gettop(L);

    lua_CompileOptions options{};
    options.optimizationLevel = 1;
    options.debugLevel = 1;
    options.typeInfoLevel = 0;
    options.coverageLevel = 0;

    size_t bytecodeSize = 0;
    char* bytecode = luau_compile(source.data(), source.size(), &options, &bytecodeSize);
    if (!bytecode || bytecodeSize == 0) {
        if (bytecode) std::free(bytecode);
        return "Couldn't compile widget script.";
    }

    int loadResult = 0;
    try {
        loadResult = luau_load(L, "widget", bytecode, bytecodeSize, 0);
    } catch (...) {
        std::free(bytecode);
        lua_settop(L, baseTop);
        return "Couldn't load widget script.";
    }
    std::free(bytecode);

    if (loadResult != 0) {
        std::string message = readLuaError(L);
        lua_settop(L, baseTop);
        return message;
    }

    int status = LUA_ERRRUN;
    try {
        DeadlineGuard deadline(state->interrupt, kLoadTimeoutMs);
        status = lua_pcall(L, 0, 1, 0);
    } catch (...) {
        lua_settop(L, baseTop);
        return "Widget script failed to initialize.";
    }
    if (status != 0) {
        std::string message = readLuaError(L);
        lua_settop(L, baseTop);
        return message;
    }

    if (!lua_istable(L, -1)) {
        lua_settop(L, baseTop);
        return "Script must return a table with a draw function.";
    }

    const int widgetIndex = lua_gettop(L);
    lua_getfield(L, widgetIndex, "draw");
    const bool hasDraw = lua_isfunction(L, -1);
    lua_pop(L, 1);
    if (!hasDraw) {
        lua_settop(L, baseTop);
        return "Script must return a table with a draw function.";
    }

    lua_getfield(L, widgetIndex, "onTap");
    const int tapType = lua_type(L, -1);
    lua_pop(L, 1);
    if (tapType != LUA_TNIL && tapType != LUA_TFUNCTION) {
        lua_settop(L, baseTop);
        return "onTap must be a function when provided.";
    }

    const int ref = lua_ref(L, widgetIndex);
    if (ref == LUA_NOREF) {
        lua_settop(L, baseTop);
        return "Couldn't keep widget script loaded.";
    }
    state->chunkRef = ref;
    lua_settop(L, baseTop);
    return {};
}

std::string renderFrame(
    WidgetState* state,
    float width,
    float height,
    float timeSeconds,
    float dtSeconds,
    double nowEpochSeconds,
    const std::string& stateJson,
    const std::string& theme,
    bool hasTap,
    float tapX,
    float tapY
) {
    lua_State* L = state->L;
    const int baseTop = lua_gettop(L);
    if (state->chunkRef == LUA_NOREF) {
        return makeOutputJson(
            false, "Widget script isn't loaded.", {}, stateJson.empty() ? "{}" : stateJson, false
        );
    }

    RenderContext rc;
    rc.width = width;
    rc.height = height;

    try {
        lua_createtable(L, 0, 16);
        const int ctxIndex = lua_gettop(L);

        lua_pushnumber(L, width);
        lua_setfield(L, ctxIndex, "width");
        lua_pushnumber(L, height);
        lua_setfield(L, ctxIndex, "height");
        lua_pushnumber(L, timeSeconds);
        lua_setfield(L, ctxIndex, "time");
        lua_pushnumber(L, dtSeconds);
        lua_setfield(L, ctxIndex, "dt");
        lua_pushnumber(L, nowEpochSeconds);
        lua_setfield(L, ctxIndex, "now");
        lua_pushlstring(L, theme.data(), theme.size());
        lua_setfield(L, ctxIndex, "theme");
        lua_pushboolean(L, theme == "dark" ? 1 : 0);
        lua_setfield(L, ctxIndex, "isDark");

        if (!pushStateTable(L, stateJson)) {
            lua_pop(L, 1);
            lua_newtable(L);
        }
        lua_setfield(L, ctxIndex, "state");

        auto pushFunction = [&](const char* name, lua_CFunction fn) {
            lua_pushlightuserdata(L, &rc);
            lua_pushcclosure(L, fn, name, 1);
            lua_setfield(L, ctxIndex, name);
        };
        pushFunction("rect", l_rect);
        pushFunction("circle", l_circle);
        pushFunction("line", l_line);
        pushFunction("arc", l_arc);
        pushFunction("text", l_text);
        pushFunction("animate", l_animate);

        lua_getref(L, state->chunkRef);
        const int widgetIndex = lua_gettop(L);

        std::string failure;
        bool failed = false;

        if (hasTap) {
            lua_getfield(L, widgetIndex, "onTap");
            if (lua_isfunction(L, -1)) {
                lua_pushvalue(L, ctxIndex);
                lua_pushnumber(L, tapX);
                lua_pushnumber(L, tapY);
                int status = LUA_ERRRUN;
                {
                    DeadlineGuard deadline(state->interrupt, kRenderTimeoutMs);
                    status = lua_pcall(L, 3, 0, 0);
                }
                if (status != 0) {
                    failure = readLuaError(L);
                    failed = true;
                    lua_pop(L, 1);
                }
            } else {
                lua_pop(L, 1);
            }
        }

        if (!failed) {
            lua_getfield(L, widgetIndex, "draw");
            if (!lua_isfunction(L, -1)) {
                failure = "draw must be a function.";
                failed = true;
                lua_pop(L, 1);
            } else {
                lua_pushvalue(L, ctxIndex);
                int status = LUA_ERRRUN;
                {
                    DeadlineGuard deadline(state->interrupt, kRenderTimeoutMs);
                    status = lua_pcall(L, 1, 0, 0);
                }
                if (status != 0) {
                    failure = readLuaError(L);
                    failed = true;
                    lua_pop(L, 1);
                }
            }
        }

        const std::string updatedState = serializeState(L, ctxIndex);
        if (failed) {
            lua_settop(L, baseTop);
            return makeOutputJson(
                false,
                failure.empty() ? (rc.error.empty() ? "Widget script failed." : rc.error) : failure,
                {},
                updatedState,
                rc.animated
            );
        }

        const std::string output = makeOutputJson(
            true,
            {},
            rc.commands,
            updatedState,
            rc.animated
        );
        lua_settop(L, baseTop);
        return output;
    } catch (const std::exception& error) {
        lua_settop(L, baseTop);
        return makeOutputJson(
            false,
            std::string("Widget runtime error: ") + error.what(),
            {},
            stateJson.empty() ? "{}" : stateJson,
            false
        );
    } catch (...) {
        lua_settop(L, baseTop);
        return makeOutputJson(
            false,
            "Widget runtime error.",
            {},
            stateJson.empty() ? "{}" : stateJson,
            false
        );
    }
}

} // namespace

extern "C" {

JNIEXPORT jlong JNICALL
Java_org_des_vesta_platform_NativeLuauWidgetBridge_nativeCreate(JNIEnv*, jclass) {
    try {
        auto* state = new WidgetState();
        lua_State* L = lua_newstate(limitedAlloc, &state->memory);
        if (!L) {
            delete state;
            return 0;
        }
        state->L = L;
        state->chunkRef = LUA_NOREF;

        luaL_openlibs(L);

        // Widgets are pure canvas scripts: no environment/filesystem/debug
        // access and no dynamic code compilation.
        lua_pushnil(L);
        lua_setglobal(L, "os");
        lua_pushnil(L);
        lua_setglobal(L, "debug");
        lua_pushnil(L);
        lua_setglobal(L, "loadstring");

        luaL_sandbox(L);

        lua_callbacks(L)->userdata = &state->interrupt;
        lua_callbacks(L)->interrupt = interruptCallback;
        return reinterpret_cast<jlong>(state);
    } catch (...) {
        return 0;
    }
}

JNIEXPORT jstring JNICALL
Java_org_des_vesta_platform_NativeLuauWidgetBridge_nativeLoad(
    JNIEnv* env,
    jclass,
    jlong handle,
    jstring source
) {
    auto* state = reinterpret_cast<WidgetState*>(handle);
    if (!state || !state->L) {
        return utf8ToJstring(env, "Widget runtime isn't initialized.");
    }
    try {
        const std::string script = jstringToUtf8(env, source);
        const std::string error = loadScript(state, script);
        return error.empty() ? nullptr : utf8ToJstring(env, error);
    } catch (...) {
        return utf8ToJstring(env, "Couldn't load widget script.");
    }
}

JNIEXPORT jstring JNICALL
Java_org_des_vesta_platform_NativeLuauWidgetBridge_nativeRender(
    JNIEnv* env,
    jclass,
    jlong handle,
    jfloat width,
    jfloat height,
    jfloat timeSeconds,
    jfloat dtSeconds,
    jdouble nowEpochSeconds,
    jstring stateJson,
    jstring theme,
    jboolean hasTap,
    jfloat tapX,
    jfloat tapY
) {
    auto* state = reinterpret_cast<WidgetState*>(handle);
    if (!state || !state->L) {
        return utf8ToJstring(
            env,
            makeOutputJson(false, "Widget runtime isn't initialized.", {}, "{}", false)
        );
    }
    try {
        const std::string stateText = jstringToUtf8(env, stateJson);
        const std::string themeText = jstringToUtf8(env, theme);
        const std::string output = renderFrame(
            state,
            width,
            height,
            timeSeconds,
            dtSeconds,
            nowEpochSeconds,
            stateText,
            themeText,
            hasTap != 0,
            tapX,
            tapY
        );
        return utf8ToJstring(env, output);
    } catch (...) {
        return utf8ToJstring(
            env,
            makeOutputJson(false, "Widget render failed.", {}, "{}", false)
        );
    }
}

JNIEXPORT void JNICALL
Java_org_des_vesta_platform_NativeLuauWidgetBridge_nativeDestroy(
    JNIEnv*,
    jclass,
    jlong handle
) {
    auto* state = reinterpret_cast<WidgetState*>(handle);
    if (!state) return;
    try {
        if (state->L) {
            clearChunk(state);
            lua_close(state->L);
            state->L = nullptr;
        }
    } catch (...) {
    }
    delete state;
}

} // extern "C"
