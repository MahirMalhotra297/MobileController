# Built by Mahir Malhotra — First Year IT Student, NIT Kurukshetra
# MIT License — free to use, modify, and distribute.
# GitHub: github.com/MahirMalhotra297


import socket
import json
import vgamepad as vg
import threading
import os
import ctypes

# High priority
try:
    import psutil
    psutil.Process(os.getpid()).nice(psutil.HIGH_PRIORITY_CLASS)
    print("Running at HIGH priority")
except:
    pass

# =============================================
# RUMBLE CALLBACK
# This function is called by ViGEmBus whenever
# the game sends a rumble/vibration command
# =============================================
connected_clients = []
clients_lock = threading.Lock()

def on_rumble(client, target, large_motor, small_motor, led_number, user_data):
    # large_motor = low frequency rumble (0-255)
    # small_motor = high frequency rumble (0-255)
    intensity = max(large_motor, small_motor)

    if intensity > 0:
        # Send haptic command back to all connected phones
        haptic_msg = json.dumps({
            "haptic": intensity,
            "large": large_motor,
            "small": small_motor
        }) + "\n"

        with clients_lock:
            for c in connected_clients[:]:
                try:
                    c.sendall(haptic_msg.encode('utf-8'))
                except:
                    connected_clients.remove(c)

gamepad = vg.VX360Gamepad()

# Register the rumble callback
gamepad.register_notification(callback_function=on_rumble)

HOST = '0.0.0.0'
PORT = 5005

# Pre-cache button constants
BTN_A    = vg.XUSB_BUTTON.XUSB_GAMEPAD_A
BTN_B    = vg.XUSB_BUTTON.XUSB_GAMEPAD_B
BTN_X    = vg.XUSB_BUTTON.XUSB_GAMEPAD_X
BTN_Y    = vg.XUSB_BUTTON.XUSB_GAMEPAD_Y
BTN_LB   = vg.XUSB_BUTTON.XUSB_GAMEPAD_LEFT_SHOULDER
BTN_RB   = vg.XUSB_BUTTON.XUSB_GAMEPAD_RIGHT_SHOULDER
BTN_START= vg.XUSB_BUTTON.XUSB_GAMEPAD_START
DPAD_U   = vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_UP
DPAD_D   = vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_DOWN
DPAD_L   = vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_LEFT
DPAD_R   = vg.XUSB_BUTTON.XUSB_GAMEPAD_DPAD_RIGHT

prev = {}

def process_input(data):
    global prev
    try:
        inp = json.loads(data)

        lx = float(inp.get('lx', 0.0))
        ly = float(inp.get('ly', 0.0))
        rx = float(inp.get('rx', 0.0))
        ry = float(inp.get('ry', 0.0))
        lt = float(inp.get('lt', 0.0))
        rt = float(inp.get('rt', 0.0))

        axes_changed = (
            prev.get('lx') != lx or prev.get('ly') != ly or
            prev.get('rx') != rx or prev.get('ry') != ry or
            prev.get('lt') != lt or prev.get('rt') != rt
        )

        if axes_changed:
            gamepad.left_joystick_float(x_value_float=lx, y_value_float=ly)
            gamepad.right_joystick_float(x_value_float=rx, y_value_float=ry)
            gamepad.left_trigger_float(value_float=lt)
            gamepad.right_trigger_float(value_float=rt)
            prev['lx'] = lx; prev['ly'] = ly
            prev['rx'] = rx; prev['ry'] = ry
            prev['lt'] = lt; prev['rt'] = rt

        buttons = inp.get('btn', {})
        dpad    = inp.get('dpad', {})

        btn_map = {
            'A': BTN_A, 'B': BTN_B, 'X': BTN_X, 'Y': BTN_Y,
            'LB': BTN_LB, 'RB': BTN_RB, 'Menu': BTN_START
        }
        dpad_map = {
            'up': DPAD_U, 'down': DPAD_D,
            'left': DPAD_L, 'right': DPAD_R
        }

        btns_changed = False
        for key, btn in btn_map.items():
            val = buttons.get(key, 0)
            if prev.get(key) != val:
                if val: gamepad.press_button(button=btn)
                else:   gamepad.release_button(button=btn)
                prev[key] = val
                btns_changed = True

        for key, btn in dpad_map.items():
            val = dpad.get(key, 0)
            if prev.get(key) != val:
                if val: gamepad.press_button(button=btn)
                else:   gamepad.release_button(button=btn)
                prev[key] = val
                btns_changed = True

        if axes_changed or btns_changed:
            gamepad.update()

    except Exception as e:
        print(f"Input error: {e}")

def handle_client(client_socket, addr):
    print(f"Phone connected from {addr}")
    client_socket.setsockopt(socket.IPPROTO_TCP, socket.TCP_NODELAY, 1)
    client_socket.setsockopt(socket.SOL_SOCKET, socket.SO_RCVBUF, 65536)

    with clients_lock:
        connected_clients.append(client_socket)

    buffer = ""
    while True:
        try:
            data = client_socket.recv(4096).decode('utf-8')
            if not data:
                print("Phone disconnected.")
                break
            buffer += data
            while '\n' in buffer:
                line, buffer = buffer.split('\n', 1)
                line = line.strip()
                if line:
                    process_input(line)
        except Exception as e:
            print(f"Client error: {e}")
            break

    with clients_lock:
        if client_socket in connected_clients:
            connected_clients.remove(client_socket)

    # Reset controller
    gamepad.left_joystick_float(x_value_float=0, y_value_float=0)
    gamepad.right_joystick_float(x_value_float=0, y_value_float=0)
    gamepad.left_trigger_float(value_float=0)
    gamepad.right_trigger_float(value_float=0)
    gamepad.update()
    prev.clear()
    client_socket.close()
    print("Waiting for reconnect...")

def start_server():
    server = socket.socket(socket.AF_INET, socket.SOCK_STREAM)
    server.setsockopt(socket.SOL_SOCKET, socket.SO_REUSEADDR, 1)
    server.bind((HOST, PORT))
    server.listen(1)
    print(f"Mobile Controller Server ready on port {PORT}")
    print("Rumble feedback enabled!")
    print("Waiting for phone...")

    while True:
        client, addr = server.accept()
        thread = threading.Thread(
            target=handle_client, args=(client, addr))
        thread.daemon = True
        thread.start()

if __name__ == "__main__":
    start_server()