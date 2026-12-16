import os
import subprocess
import sys
import json
import time
import secrets
import string
from datetime import datetime
from werkzeug.security import generate_password_hash, check_password_hash

# --- АВТО-УСТАНОВКА ЗАВИСИМОСТЕЙ ---
def install_deps():
    deps = ['flask', 'flask-cors', 'pyngrok', 'flask-sock', 'flask-sqlalchemy']
    for dep in deps:
        try:
            __import__(dep.replace('-', '_'))
        except ImportError:
            print(f"Установка {dep}...")
            subprocess.check_call([sys.executable, "-m", "pip", "install", dep])

install_deps()

from flask import Flask, request, jsonify, make_response
from flask_sock import Sock
from flask_cors import CORS
from flask_sqlalchemy import SQLAlchemy
from pyngrok import ngrok
from sqlalchemy import or_, text
from simple_websocket import ConnectionClosed

app = Flask(__name__)
CORS(app)
sock = Sock(app)

# --- ФИКС ДЛЯ NGROK (Убирает 307 Temporary Redirect) ---
@app.after_request
def add_ngrok_skip_header(response):
    response.headers['ngrok-skip-browser-warning'] = 'true'
    return response

# --- ИНТЕГРАЦИЯ С GOOGLE DRIVE (ДЛЯ COLAB) ---
def setup_colab_storage():
    try:
        from google.colab import drive
        print("Монтирование Google Drive...")
        drive.mount('/content/drive')
        db_path = '/content/drive/MyDrive/MessengerData'
        if not os.path.exists(db_path):
            os.makedirs(db_path)
        return db_path
    except ImportError:
        try:
            return os.path.abspath(os.path.dirname(__file__))
        except NameError:
            return os.getcwd()

storage_path = setup_colab_storage()
db_file = os.path.join(storage_path, 'messenger.db')

# --- ПРОВЕРКА ЦЕЛОСТНОСТИ БАЗЫ ДАННЫХ ---
if os.path.exists(db_file):
    print("Проверка целостности базы данных...")
    # Простейший способ проверить sqlite файл на повреждения перед инициализацией SQLAlchemy
    import sqlite3
    try:
        conn = sqlite3.connect(db_file)
        conn.execute("PRAGMA integrity_check").fetchone()
        conn.close()
        print("База данных в порядке.")
    except sqlite3.DatabaseError:
        print("!!! ОБНАРУЖЕНО ПОВРЕЖДЕНИЕ БАЗЫ ДАННЫХ !!!")
        backup_name = f"messenger_corrupted_{int(time.time())}.db"
        os.rename(db_file, os.path.join(storage_path, backup_name))
        print(f"Поврежденный файл переименован в {backup_name}. Создается новая база.")

# --- НАСТРОЙКА БАЗЫ ДАННЫХ (SQLite) ---
app.config['SQLALCHEMY_DATABASE_URI'] = 'sqlite:///' + db_file
app.config['SQLALCHEMY_TRACK_MODIFICATIONS'] = False
db = SQLAlchemy(app)

# --- МОДЕЛИ ДАННЫХ ---
class User(db.Model):
    id = db.Column(db.String(64), primary_key=True)
    password_hash = db.Column(db.String(256), nullable=True)
    name = db.Column(db.String(128))
    pub_key = db.Column(db.Text)
    bio = db.Column(db.String(256), default="")
    avatar = db.Column(db.Text, default="")
    last_seen = db.Column(db.DateTime, default=datetime.utcnow)

class Message(db.Model):
    id = db.Column(db.Integer, primary_key=True)
    sender_id = db.Column(db.String(64), index=True)
    receiver_id = db.Column(db.String(64), index=True)
    content_json = db.Column(db.Text)
    is_group = db.Column(db.Boolean, default=False)
    is_delivered = db.Column(db.Boolean, default=False)
    timestamp = db.Column(db.Float, default=time.time)

class Group(db.Model):
    id = db.Column(db.String(64), primary_key=True)
    name = db.Column(db.String(128))
    creator_id = db.Column(db.String(64))

class GroupMember(db.Model):
    id = db.Column(db.Integer, primary_key=True)
    group_id = db.Column(db.String(64), db.ForeignKey('group.id'))
    user_id = db.Column(db.String(64), db.ForeignKey('user.id'))

with app.app_context():
    db.create_all()

# --- ВСПОМОГАТЕЛЬНЫЕ ФУНКЦИИ ДЛЯ АВТО-ГЕНЕРАЦИИ УЧЕТНЫХ ДАННЫХ ---
def generate_user_id():
    chars = "0123456789ABCDEF"
    while True:
        uid = "".join(secrets.choice(chars) for _ in range(6))
        if not User.query.get(uid):
            return uid

def generate_password():
    alphabet = string.ascii_letters + string.digits
    return "".join(secrets.choice(alphabet) for _ in range(10))

# --- СЛОВАРЬ АКТИВНЫХ СОЕДИНЕНИЙ ---
online_clients = {}

def safe_send(user_id, payload):
    ws = online_clients.get(user_id)
    if ws:
        try:
            ws.send(payload)
            return True
        except:
            if user_id in online_clients:
                del online_clients[user_id]
    return False

@app.route('/')
def health_check():
    return jsonify({
        "status": "active",
        "online_count": len(online_clients),
        "total_users": User.query.count(),
        "storage": storage_path
    })

@app.route('/api/register', methods=['POST'])
def http_register():
    uid = generate_user_id()
    password = generate_password()
    pwd_hash = generate_password_hash(password)
    req_data = request.get_json(silent=True) or {}
    name = req_data.get("name", f"User {uid}")

    user = User(id=uid, password_hash=pwd_hash, name=name)
    db.session.add(user)
    db.session.commit()
    return jsonify({
        "status": "success",
        "id": uid,
        "password": password
    })

@app.route('/api/login', methods=['POST'])
def http_login():
    data = request.get_json(silent=True) or {}
    uid = data.get("id")
    password = data.get("password")
    if not uid or not password:
        return jsonify({"status": "error", "message": "Missing ID or password"}), 400

    user = User.query.get(uid)
    if not user:
        return jsonify({"status": "error", "message": "User not found"}), 404

    if user.password_hash and not check_password_hash(user.password_hash, password):
        return jsonify({"status": "error", "message": "Invalid password"}), 401

    if not user.password_hash:
        user.password_hash = generate_password_hash(password)
        db.session.commit()

    return jsonify({"status": "success", "id": uid, "name": user.name})

@app.route('/api/rotate_password', methods=['POST'])
def http_rotate_password():
    data = request.get_json(silent=True) or {}
    uid = data.get("id")
    password = data.get("password")
    if not uid or not password:
        return jsonify({"status": "error", "message": "Missing ID or password"}), 400

    user = User.query.get(uid)
    if not user or (user.password_hash and not check_password_hash(user.password_hash, password)):
        return jsonify({"status": "error", "message": "Invalid ID or password"}), 401

    new_password = generate_password()
    user.password_hash = generate_password_hash(new_password)
    db.session.commit()

    return jsonify({"status": "success", "new_password": new_password})

@sock.route('/')
def messenger_backend(ws):
    user_id = None
    try:
        while True:
            raw_data = ws.receive(timeout=60)
            if not raw_data: break

            data = json.loads(raw_data)
            action = data.get("action")

            if action == "create_account":
                uid = generate_user_id()
                password = generate_password()
                pwd_hash = generate_password_hash(password)
                name = data.get("name", f"User {uid}")
                user = User(id=uid, password_hash=pwd_hash, name=name, pub_key=data.get("pub_key"))
                db.session.add(user)
                db.session.commit()
                ws.send(json.dumps({
                    "action": "account_created",
                    "id": uid,
                    "password": password
                }))

            elif action == "register":
                req_id = data.get("id")
                req_pwd = data.get("password")

                user = User.query.get(req_id)
                if user:
                    if user.password_hash and req_pwd and not check_password_hash(user.password_hash, req_pwd):
                        ws.send(json.dumps({
                            "action": "auth_error",
                            "message": "Invalid ID or password"
                        }))
                        continue
                    elif not user.password_hash and req_pwd:
                        user.password_hash = generate_password_hash(req_pwd)
                else:
                    pwd_to_set = req_pwd if req_pwd else generate_password()
                    user = User(id=req_id, password_hash=generate_password_hash(pwd_to_set))
                    db.session.add(user)

                user_id = req_id
                online_clients[user_id] = ws

                user.name = data.get("name", user.name or f"User {user_id}")
                user.pub_key = data.get("pub_key", user.pub_key)
                user.bio = data.get("bio", user.bio)
                user.avatar = data.get("avatar", user.avatar)
                user.last_seen = datetime.utcnow()
                db.session.commit()

                print(f"[AUTH] {user_id} is now online.")
                ws.send(json.dumps({"action": "register_success", "id": user_id}))

                pending_msgs = Message.query.filter_by(receiver_id=user_id, is_delivered=False).all()
                if pending_msgs:
                    for msg in pending_msgs:
                        if safe_send(user_id, msg.content_json):
                            msg.is_delivered = True
                    db.session.commit()

            elif action == "rotate_password":
                req_pwd = data.get("password")
                target_id = data.get("id", user_id)
                user = User.query.get(target_id) if target_id else None
                if not user or (user.password_hash and not check_password_hash(user.password_hash, req_pwd)):
                    ws.send(json.dumps({
                        "action": "auth_error",
                        "message": "Cannot rotate password: Invalid credentials"
                    }))
                else:
                    new_password = generate_password()
                    user.password_hash = generate_password_hash(new_password)
                    db.session.commit()
                    ws.send(json.dumps({
                        "action": "password_rotated",
                        "new_password": new_password
                    }))

            elif action == "route":
                target = data.get("to")
                msg_payload = {
                    "action": "incoming",
                    "from": user_id,
                    "data": data.get("data"),
                    "timestamp": time.time()
                }
                payload_str = json.dumps(msg_payload)

                new_msg = Message(
                    sender_id=user_id,
                    receiver_id=target,
                    content_json=payload_str,
                    is_group=False,
                    timestamp=msg_payload["timestamp"]
                )

                if safe_send(target, payload_str):
                    new_msg.is_delivered = True

                db.session.add(new_msg)
                db.session.commit()

            elif action == "create_group":
                gid = data.get("group_id")
                gname = data.get("name")
                if not Group.query.get(gid):
                    new_group = Group(id=gid, name=gname, creator_id=user_id)
                    db.session.add(new_group)
                    db.session.add(GroupMember(group_id=gid, user_id=user_id))
                    db.session.commit()

            elif action == "join_group":
                gid = data.get("group_id")
                if not GroupMember.query.filter_by(group_id=gid, user_id=user_id).first():
                    db.session.add(GroupMember(group_id=gid, user_id=user_id))
                    db.session.commit()

            elif action == "group_route":
                gid = data.get("group_id")
                members = GroupMember.query.filter_by(group_id=gid).all()
                for member in members:
                    if member.user_id != user_id:
                        group_payload = json.dumps({
                            "action": "incoming",
                            "from": user_id,
                            "group_id": gid,
                            "data": data.get("data"),
                            "timestamp": time.time()
                        })
                        safe_send(member.user_id, group_payload)

            elif action == "get_pub_key":
                target = data.get("target")
                t_user = User.query.get(target)
                if t_user:
                    ws.send(json.dumps({
                        "action": "pub_key_response",
                        "target": target,
                        "pub_key": t_user.pub_key,
                        "name": t_user.name,
                        "avatar": t_user.avatar
                    }))

            elif action == "get_history":
                chat_with = data.get("with")
                history = Message.query.filter(
                    or_(
                        (Message.sender_id == user_id) & (Message.receiver_id == chat_with),
                        (Message.sender_id == chat_with) & (Message.receiver_id == user_id)
                    )
                ).order_by(Message.timestamp.desc()).limit(50).all()

                messages = [json.loads(m.content_json) for m in reversed(history)]
                ws.send(json.dumps({
                    "action": "history_response",
                    "with": chat_with,
                    "messages": messages
                }))

    except (ConnectionClosed, Exception) as e:
        print(f"[DISCONNECT] {user_id} disconnected. Reason: {e}")
    finally:
        if user_id and user_id in online_clients:
            del online_clients[user_id]

if __name__ == '__main__':
    NGROK_TOKEN = "dont read"
    if NGROK_TOKEN == "ТВОЙ_ТОКЕН_ЗДЕСЬ":
        print("!!! ОШИБКА: Сначала получи токен на https://dashboard.ngrok.com/")
    else:
        try:
            try:
                ngrok.set_auth_token(NGROK_TOKEN)
            except Exception:
                pass  # Токен уже сохранён в конфиге, пропускаем

            ngrok.kill()  # Закрываем старые туннели от прошлых запусков, чтобы не превысить лимит
            public_url = ngrok.connect(5000)
            print(f"\n[SERVER] Мессенджер запущен!")
            print(f"[URL] Публичный адрес: {public_url.public_url}")
            print(f"[STORAGE] Путь к БД: {storage_path}")

            app.run(port=5000, host='0.0.0.0', debug=False, threaded=True)
        except Exception as e:
            print(f"Ошибка запуска: {e}")
            pass
