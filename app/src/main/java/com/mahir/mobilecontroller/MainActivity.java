// Built by Mahir Malhotra — First Year IT Student, NIT Kurukshetra
// Built with assistance from AI tools for learning and prototyping
// GitHub: github.com/MahirMalhotra297

package com.mahir.mobilecontroller;

import android.content.BroadcastReceiver;
import android.content.Context;
import android.content.Intent;
import android.content.IntentFilter;
import android.hardware.Sensor;
import android.hardware.SensorEvent;
import android.hardware.SensorEventListener;
import android.hardware.SensorManager;
import android.os.BatteryManager;
import android.os.Bundle;
import android.os.VibrationEffect;
import android.os.Vibrator;
import android.view.MotionEvent;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.SeekBar;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;
import java.io.PrintWriter;
import java.net.Socket;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

public class MainActivity extends AppCompatActivity implements SensorEventListener {

    // UI
    private Button btnXboxTab, btnWheelTab, btnConnectionToggle;
    private Button btnLT, btnRT, btnLB, btnRB;
    private Button btnA, btnB, btnX, btnY, btnMenu;
    private Button btnDpadUp, btnDpadDown, btnDpadLeft, btnDpadRight;
    private Button btnBrake, btnGas, btnHandbrake, btnGearUp, btnGearDown, btnCalibrate;
    private TextView tvStatus, tvSteering, tvThrottle, tvBattery;
    private JoystickView leftJoystick, rightJoystick, rightJoystickWheel;
    private View xboxLayout, wheelLayout;
    private SeekBar sliderGas, sliderBrake;
    private ExecutorService hapticExecutor = Executors.newSingleThreadExecutor();
    private volatile boolean listeningForHaptic = false;

    // NETWORKING
    private Socket tcpSocket;
    private PrintWriter tcpWriter;
    private ExecutorService executor = Executors.newFixedThreadPool(2);
    private boolean useWifi = false;
    private static final String USB_IP   = "127.0.0.1";
    private static final String WIFI_IP  = "YOUR_WIFI_IP_HERE";
    private static final int    PORT     = 5005;

    // SENSORS
    private SensorManager sensorManager;
    private Sensor rotationSensor;
    private float tiltAngle = 0f;
    private float tiltOffset = 0f;
    private static final float DEAD_ZONE = 0.08f;

    // VIBRATION
    private Vibrator vibrator;

    // CONTROLLER STATE
    private boolean isWheelMode = false;
    private boolean btnAState, btnBState, btnXState, btnYState;
    private boolean btnLBState, btnRBState, btnMenuState;
    private boolean dpadUp, dpadDown, dpadLeft, dpadRight;
    private float ltValue = 0f, rtValue = 0f;
    private float leftX = 0f, leftY = 0f;
    private float rightX = 0f, rightY = 0f;
    private float gasValue = 0f, brakeValue = 0f;

    // OPTIMIZATION — track previous state to only send when changed
    private String lastJson = "";

    // BATTERY
    private BroadcastReceiver batteryReceiver = new BroadcastReceiver() {
        @Override
        public void onReceive(Context context, Intent intent) {
            int level   = intent.getIntExtra(BatteryManager.EXTRA_LEVEL, -1);
            int scale   = intent.getIntExtra(BatteryManager.EXTRA_SCALE, -1);
            int percent = (int)((level / (float) scale) * 100);
            runOnUiThread(() -> {
                tvBattery.setText("🔋 " + percent + "%");
                if (percent <= 20) {
                    tvBattery.setTextColor(0xFFe63946);
                    if (percent <= 15) hapticBump();
                } else {
                    tvBattery.setTextColor(0xFF444444);
                }
            });
        }
    };

    private void startHapticListener() {
        listeningForHaptic = true;
        hapticExecutor.execute(() -> {
            while (listeningForHaptic) {
                try {
                    if (tcpSocket == null || tcpSocket.isClosed()) {
                        Thread.sleep(500);
                        continue;
                    }

                    // Read incoming data from server
                    java.io.BufferedReader reader = new java.io.BufferedReader(
                            new java.io.InputStreamReader(tcpSocket.getInputStream()));

                    String line;
                    while ((line = reader.readLine()) != null) {
                        try {
                            org.json.JSONObject msg = new org.json.JSONObject(line);
                            if (msg.has("haptic")) {
                                int intensity = msg.getInt("haptic");
                                int large = msg.optInt("large", intensity);
                                int small = msg.optInt("small", intensity);
                                triggerGameHaptic(large, small);
                            }
                        } catch (Exception e) {
                            // not a haptic message, ignore
                        }
                    }
                } catch (Exception e) {
                    try { Thread.sleep(1000); } catch (InterruptedException ie) {}
                }
            }
        });
    }

    private void triggerGameHaptic(int large, int small) {
        if (vibrator == null || !vibrator.hasVibrator()) return;

        // Map 0-255 game rumble to vibration amplitude
        int largeAmp  = (int)(large  / 255f * 255);
        int smallAmp  = (int)(small  / 255f * 200);

        // Large motor = long low rumble, small motor = short sharp buzz
        long[] timings    = {0, 80, 20, 40};
        int[]  amplitudes = {0, largeAmp, 0, smallAmp};

        if (largeAmp > 0 || smallAmp > 0) {
            vibrator.vibrate(VibrationEffect.createWaveform(
                    timings, amplitudes, -1));
        }
    }

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        getSupportActionBar().hide();
        getWindow().setFlags(
                WindowManager.LayoutParams.FLAG_FULLSCREEN,
                WindowManager.LayoutParams.FLAG_FULLSCREEN);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        setContentView(R.layout.activity_main);

        setupViews();
        setupSensors();
        vibrator = (Vibrator) getSystemService(Context.VIBRATOR_SERVICE);
        registerReceiver(batteryReceiver,
                new IntentFilter(Intent.ACTION_BATTERY_CHANGED));
        connectToServer();
        startSendingData();
    }

    private void setupViews() {
        xboxLayout  = findViewById(R.id.xboxLayout);
        wheelLayout = findViewById(R.id.wheelLayout);
        tvStatus    = findViewById(R.id.tvStatus);
        tvSteering  = findViewById(R.id.tvSteering);
        tvThrottle  = findViewById(R.id.tvThrottle);
        tvBattery   = findViewById(R.id.tvBattery);

        btnXboxTab          = findViewById(R.id.btnXboxTab);
        btnWheelTab         = findViewById(R.id.btnWheelTab);
        btnConnectionToggle = findViewById(R.id.btnConnectionToggle);
        btnLT        = findViewById(R.id.btnLT);
        btnRT        = findViewById(R.id.btnRT);
        btnLB        = findViewById(R.id.btnLB);
        btnRB        = findViewById(R.id.btnRB);
        btnA         = findViewById(R.id.btnA);
        btnB         = findViewById(R.id.btnB);
        btnX         = findViewById(R.id.btnX);
        btnY         = findViewById(R.id.btnY);
        btnMenu      = findViewById(R.id.btnMenu);
        btnDpadUp    = findViewById(R.id.btnDpadUp);
        btnDpadDown  = findViewById(R.id.btnDpadDown);
        btnDpadLeft  = findViewById(R.id.btnDpadLeft);
        btnDpadRight = findViewById(R.id.btnDpadRight);
        btnBrake     = findViewById(R.id.btnBrake);
        btnGas       = findViewById(R.id.btnGas);
        btnHandbrake = findViewById(R.id.btnHandbrake);
        btnGearUp    = findViewById(R.id.btnGearUp);
        btnGearDown  = findViewById(R.id.btnGearDown);
        btnCalibrate = findViewById(R.id.btnCalibrate);
        sliderGas    = findViewById(R.id.sliderGas);
        sliderBrake  = findViewById(R.id.sliderBrake);
        leftJoystick       = findViewById(R.id.leftJoystick);
        rightJoystick      = findViewById(R.id.rightJoystick);
        rightJoystickWheel = findViewById(R.id.rightJoystickWheel);

        leftJoystick.setJoystickListener((x, y) -> {
            leftX = applyDeadZone(x);
            leftY = applyDeadZone(y);
        });
        rightJoystick.setJoystickListener((x, y) -> {
            rightX = applyDeadZone(x);
            rightY = applyDeadZone(y);
        });
        rightJoystickWheel.setJoystickListener((x, y) -> {
            rightX = applyDeadZone(x);
            rightY = applyDeadZone(y);
        });

        btnCalibrate.setOnClickListener(v -> {
            tiltOffset = tiltAngle;
            hapticBump();
        });

        btnXboxTab.setOnClickListener(v  -> switchToXbox());
        btnWheelTab.setOnClickListener(v -> switchToWheel());

        btnConnectionToggle.setOnClickListener(v -> {
            useWifi = !useWifi;
            btnConnectionToggle.setText(useWifi ? "WiFi" : "USB");
            btnConnectionToggle.setTextColor(
                    useWifi ? 0xFF39ff14 : 0xFF444444);
            try { if (tcpSocket != null) tcpSocket.close(); }
            catch (Exception e) { e.printStackTrace(); }
            tcpWriter = null;
            tcpSocket = null;
            tvStatus.setText("● CONNECTING...");
            tvStatus.setTextColor(0xFFf7b731);
            connectToServer();
        });

        sliderGas.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                gasValue = p / 100f;
                tvThrottle.setText("THROTTLE: " + p + "%");
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {
                s.setProgress(0);
                gasValue = 0f;
                tvThrottle.setText("THROTTLE: 0%");
            }
        });

        sliderBrake.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar s, int p, boolean fromUser) {
                brakeValue = p / 100f;
            }
            @Override public void onStartTrackingTouch(SeekBar s) {}
            @Override public void onStopTrackingTouch(SeekBar s) {
                s.setProgress(0);
                brakeValue = 0f;
            }
        });

        setupButtonListeners();
    }

    // Apply dead zone — ignores tiny movements near center
    private float applyDeadZone(float value) {
        if (Math.abs(value) < DEAD_ZONE) return 0f;
        return (value - Math.signum(value) * DEAD_ZONE) / (1f - DEAD_ZONE);
    }

    private void setupButtonListeners() {
        btnLT.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN ||
                    e.getAction() == MotionEvent.ACTION_MOVE) {
                float newVal = Math.min(e.getPressure() * 2f, 1.0f);
                if (ltValue == 0f) hapticTick(); // only on first press
                ltValue = newVal;
            } else if (e.getAction() == MotionEvent.ACTION_UP) {
                ltValue = 0f;
            }
            return true;
        });

        btnRT.setOnTouchListener((v, e) -> {
            if (e.getAction() == MotionEvent.ACTION_DOWN ||
                    e.getAction() == MotionEvent.ACTION_MOVE) {
                float newVal = Math.min(e.getPressure() * 2f, 1.0f);
                if (rtValue == 0f) hapticTick();
                rtValue = newVal;
            } else if (e.getAction() == MotionEvent.ACTION_UP) {
                rtValue = 0f;
            }
            return true;
        });

        btnLB.setOnTouchListener((v, e) -> {
            boolean pressed = e.getAction() != MotionEvent.ACTION_UP;
            if (pressed && !btnLBState) hapticTick();
            btnLBState = pressed;
            return true;
        });

        btnRB.setOnTouchListener((v, e) -> {
            boolean pressed = e.getAction() != MotionEvent.ACTION_UP;
            if (pressed && !btnRBState) hapticTick();
            btnRBState = pressed;
            return true;
        });

        btnA.setOnTouchListener((v, e) -> {
            boolean pressed = e.getAction() != MotionEvent.ACTION_UP;
            if (pressed && !btnAState) hapticTick();
            btnAState = pressed;
            return true;
        });

        btnB.setOnTouchListener((v, e) -> {
            boolean pressed = e.getAction() != MotionEvent.ACTION_UP;
            if (pressed && !btnBState) hapticTick();
            btnBState = pressed;
            return true;
        });

        btnX.setOnTouchListener((v, e) -> {
            boolean pressed = e.getAction() != MotionEvent.ACTION_UP;
            if (pressed && !btnXState) hapticTick();
            btnXState = pressed;
            return true;
        });

        btnY.setOnTouchListener((v, e) -> {
            boolean pressed = e.getAction() != MotionEvent.ACTION_UP;
            if (pressed && !btnYState) hapticTick();
            btnYState = pressed;
            return true;
        });

        btnMenu.setOnTouchListener((v, e) -> {
            boolean pressed = e.getAction() != MotionEvent.ACTION_UP;
            if (pressed && !btnMenuState) hapticTick();
            btnMenuState = pressed;
            return true;
        });

        btnDpadUp.setOnTouchListener((v, e) -> {
            boolean pressed = e.getAction() != MotionEvent.ACTION_UP;
            if (pressed && !dpadUp) hapticTick();
            dpadUp = pressed;
            return true;
        });

        btnDpadDown.setOnTouchListener((v, e) -> {
            boolean pressed = e.getAction() != MotionEvent.ACTION_UP;
            if (pressed && !dpadDown) hapticTick();
            dpadDown = pressed;
            return true;
        });

        btnDpadLeft.setOnTouchListener((v, e) -> {
            boolean pressed = e.getAction() != MotionEvent.ACTION_UP;
            if (pressed && !dpadLeft) hapticTick();
            dpadLeft = pressed;
            return true;
        });

        btnDpadRight.setOnTouchListener((v, e) -> {
            boolean pressed = e.getAction() != MotionEvent.ACTION_UP;
            if (pressed && !dpadRight) hapticTick();
            dpadRight = pressed;
            return true;
        });

        btnHandbrake.setOnTouchListener((v, e) -> {
            boolean pressed = e.getAction() != MotionEvent.ACTION_UP;
            if (pressed && !btnAState) hapticBump();
            btnAState = pressed;
            return true;
        });

        btnGearUp.setOnTouchListener((v, e) -> {
            boolean pressed = e.getAction() != MotionEvent.ACTION_UP;
            if (pressed && !btnRBState) hapticTick();
            btnRBState = pressed;
            return true;
        });

        btnGearDown.setOnTouchListener((v, e) -> {
            boolean pressed = e.getAction() != MotionEvent.ACTION_UP;
            if (pressed && !btnLBState) hapticTick();
            btnLBState = pressed;
            return true;
        });
    }

    private void switchToXbox() {
        isWheelMode = false;
        xboxLayout.setVisibility(View.VISIBLE);
        wheelLayout.setVisibility(View.GONE);
        btnXboxTab.setTextColor(0xFF39ff14);
        btnXboxTab.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFF001a04));
        btnWheelTab.setTextColor(0xFF444444);
        btnWheelTab.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFF111111));
        leftX = 0f; rightX = 0f; rightY = 0f;
        // Switch to normal sensor rate when not in wheel mode
        sensorManager.unregisterListener(this);
    }

    private void switchToWheel() {
        isWheelMode = true;
        xboxLayout.setVisibility(View.GONE);
        wheelLayout.setVisibility(View.VISIBLE);
        btnWheelTab.setTextColor(0xFF39ff14);
        btnWheelTab.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFF001a04));
        btnXboxTab.setTextColor(0xFF444444);
        btnXboxTab.setBackgroundTintList(
                android.content.res.ColorStateList.valueOf(0xFF111111));
        tiltOffset = tiltAngle;
        // Register sensor at game rate only when needed
        if (rotationSensor != null)
            sensorManager.registerListener(this, rotationSensor,
                    SensorManager.SENSOR_DELAY_GAME);
    }

    private void setupSensors() {
        sensorManager = (SensorManager) getSystemService(Context.SENSOR_SERVICE);
        rotationSensor = sensorManager.getDefaultSensor(
                Sensor.TYPE_GAME_ROTATION_VECTOR);
    }

    @Override
    public void onSensorChanged(SensorEvent event) {
        if (event.sensor.getType() == Sensor.TYPE_GAME_ROTATION_VECTOR
                && isWheelMode) {
            float[] rotMatrix = new float[9];
            SensorManager.getRotationMatrixFromVector(rotMatrix, event.values);
            float[] orientation = new float[3];
            SensorManager.getOrientation(rotMatrix, orientation);
            tiltAngle = orientation[1];

            float steering = (tiltAngle - tiltOffset) / 0.3f;
            steering = Math.max(-1.0f, Math.min(1.0f, steering));
            leftX = -steering;

            final int deg = (int)((tiltAngle - tiltOffset) * 57.3f);
            runOnUiThread(() ->
                    tvSteering.setText("TILT  ←  " + deg + "°  →"));
        }
    }

    @Override
    public void onAccuracyChanged(Sensor sensor, int accuracy) {}

    private void connectToServer() {
        executor.execute(() -> {
            try {
                String ip = useWifi ? WIFI_IP : USB_IP;
                Socket socket = new Socket(ip, PORT);
                // TCP_NODELAY — instant packet delivery, no buffering
                socket.setTcpNoDelay(true);
                // Optimized buffer sizes
                socket.setSendBufferSize(8192);
                socket.setReceiveBufferSize(8192);
                PrintWriter writer = new PrintWriter(
                        socket.getOutputStream(), true);
                this.tcpSocket = socket;
                this.tcpWriter = writer;
                runOnUiThread(() -> {
                    tvStatus.setText("● CONNECTED");
                    tvStatus.setTextColor(0xFF39ff14);
                });
                hapticBump();
                startHapticListener();
            } catch (Exception e) {
                runOnUiThread(() -> {
                    tvStatus.setText("● DISCONNECTED");
                    tvStatus.setTextColor(0xFFe63946);
                });
                try { Thread.sleep(3000); }
                catch (InterruptedException ie) {}
                connectToServer();
            }
        });
    }

    private void startSendingData() {
        executor.execute(() -> {
            // Reusable StringBuilder — avoids garbage collection
            StringBuilder sb = new StringBuilder(256);

            while (true) {
                try {
                    Thread.sleep(16); // 60Hz
                    if (tcpWriter == null) continue;

                    float sendLT = isWheelMode ? brakeValue : ltValue;
                    float sendRT = isWheelMode ? gasValue   : rtValue;

                    // Build JSON using StringBuilder — faster than String.format
                    sb.setLength(0);
                    sb.append("{\"lx\":").append(round3(leftX))
                            .append(",\"ly\":").append(round3(-leftY))
                            .append(",\"rx\":").append(round3(rightX))
                            .append(",\"ry\":").append(round3(-rightY))
                            .append(",\"lt\":").append(round3(sendLT))
                            .append(",\"rt\":").append(round3(sendRT))
                            .append(",\"btn\":{\"A\":").append(btnAState   ? 1:0)
                            .append(",\"B\":").append(btnBState   ? 1:0)
                            .append(",\"X\":").append(btnXState   ? 1:0)
                            .append(",\"Y\":").append(btnYState   ? 1:0)
                            .append(",\"LB\":").append(btnLBState  ? 1:0)
                            .append(",\"RB\":").append(btnRBState  ? 1:0)
                            .append(",\"Menu\":").append(btnMenuState? 1:0)
                            .append("},\"dpad\":{\"up\":").append(dpadUp    ? 1:0)
                            .append(",\"down\":").append(dpadDown  ? 1:0)
                            .append(",\"left\":").append(dpadLeft  ? 1:0)
                            .append(",\"right\":").append(dpadRight ? 1:0)
                            .append("}}");

                    String json = sb.toString();

                    // OPTIMIZATION: only send if state changed
                    if (!json.equals(lastJson)) {
                        tcpWriter.println(json);
                        lastJson = json;
                    }

                } catch (Exception e) {
                    tcpWriter = null;
                    tcpSocket = null;
                    runOnUiThread(() -> {
                        tvStatus.setText("● DISCONNECTED");
                        tvStatus.setTextColor(0xFFe63946);
                    });
                    hapticBump();
                    connectToServer();
                    break;
                }
            }
        });
    }

    // Round to 3 decimal places efficiently
    private String round3(float val) {
        return String.valueOf(Math.round(val * 1000) / 1000f);
    }

    private void hapticTick() {
        if (vibrator != null && vibrator.hasVibrator())
            vibrator.vibrate(VibrationEffect.createOneShot(
                    20, VibrationEffect.DEFAULT_AMPLITUDE));
    }

    private void hapticBump() {
        if (vibrator != null && vibrator.hasVibrator())
            vibrator.vibrate(VibrationEffect.createWaveform(
                    new long[]{0, 50, 30, 80},
                    new int[]{0, 200, 0, 255}, -1));
    }

    @Override
    protected void onResume() {
        super.onResume();
        // Only register sensor in wheel mode
        if (isWheelMode && rotationSensor != null)
            sensorManager.registerListener(this, rotationSensor,
                    SensorManager.SENSOR_DELAY_GAME);
    }

    @Override
    protected void onPause() {
        super.onPause();
        sensorManager.unregisterListener(this);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            unregisterReceiver(batteryReceiver);
            listeningForHaptic = false;
            hapticExecutor.shutdown();
            if (tcpSocket != null) tcpSocket.close();
        } catch (Exception e) { e.printStackTrace(); }
        executor.shutdown();
    }
}