import base64
import binascii
from datetime import datetime
import os

from cryptography.exceptions import InvalidTag
from fastapi import FastAPI, HTTPException
from cryptography.hazmat.primitives import hashes, serialization
from cryptography.hazmat.primitives.asymmetric import padding, rsa
from cryptography.hazmat.primitives.ciphers.aead import AESGCM
from pydantic import BaseModel
app = FastAPI()

state = {
    "public_key": None,
    "aes_key": None,
    "message": None,
}


class RegisterKeyRequest(BaseModel):
    public_key: str

class MessageRequest(BaseModel):
    ciphertext: str

@app.post("/register-key")
def register_key(req: RegisterKeyRequest):
    try:
        key_data = base64.b64decode(req.public_key, validate=True)
        public_key = serialization.load_der_public_key(key_data)

    except (binascii.Error, ValueError):
        raise HTTPException(400, "Niepoprawny klucz publiczny")

    if not isinstance(public_key, rsa.RSAPublicKey):
        raise HTTPException(400, "Błędny klucz RSA!")

    state["public_key"] = public_key
    return {"status": "OK"}

@app.get("/get-secret")
def get_secret():
    if state["public_key"] is None:
        raise HTTPException(400, "Najpierw wywołaj /register-key")

    if state["aes_key"] is None:
        state["aes_key"] = AESGCM.generate_key(bit_length=256)

    encrypted = state["public_key"].encrypt(
        state["aes_key"],
        padding.OAEP(
            mgf=padding.MGF1(algorithm=hashes.SHA1()),
            algorithm=hashes.SHA256(),
            label=None,
        ),
    )
    return {"encrypted_secret": base64.b64encode(encrypted).decode()}

@app.get("/get-message")
def get_message():
    if state["aes_key"] is None:
        raise HTTPException(400, "Najpierw wywołaj /get-secret")

    if state["message"]:
        text = f"Twoja wiadomość: {state['message']}, {datetime.now()}"
        state["message"] = None
    else:
        text = f"Dzień, w którym wypiłem 5 kaw: {datetime.now()}"

    iv = os.urandom(12)

    encrypted = AESGCM(state["aes_key"]).encrypt(iv, text.encode("utf-8"), None)

    return {"ciphertext": base64.b64encode(iv + encrypted).decode()}

@app.post("/send-message")
def send_message(req: MessageRequest):
    if state["aes_key"] is None:
        raise HTTPException(400, "Najpierw wywołaj /get-secret")
    try:
        data = base64.b64decode(req.ciphertext, validate=True)
        text = AESGCM(state["aes_key"]).decrypt(data[:12], data[12:], None).decode('utf-8')
    except(ValueError, InvalidTag):
        raise HTTPException(400, "Nie udało się odszyfrowac")
    print("Emulator-server: ", text)
    state["message"] = text
    return {"received": text}