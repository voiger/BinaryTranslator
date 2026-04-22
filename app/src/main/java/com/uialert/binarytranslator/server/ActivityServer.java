package com.uialert.binarytranslator.server;

import androidx.appcompat.app.AppCompatActivity;

import android.graphics.Color;
import android.os.Bundle;
import android.view.SurfaceView;
import android.view.View;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.RadioGroup;
import android.widget.SeekBar;
import android.widget.TextView;

import com.uialert.binarytranslator.R;

import java.util.Random;

public class ActivityServer extends AppCompatActivity {
    
    private EngineSurfaceViewServer.Engine engine;
    private ModelServer modelServer;
    
    // UI элементы
    private RadioGroup modeRadioGroup;
    private LinearLayout textInputLayout;
    private EditText textInput;
    private Button sendTextButton;
    private SeekBar speedSeekBar;
    private TextView speedValueText;
    private LinearLayout canvasControls;
    private Button clearCanvasButton;
    private Button fillRandomButton;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_server);
        
        SurfaceView surfaceView = findViewById(R.id.surfaceView);
        engine = new EngineSurfaceViewServer.Engine(surfaceView.getHolder(), this);
        modelServer = engine.getModelServer();
        
        initUI();
    }
    
    private void initUI() {
        modeRadioGroup = findViewById(R.id.modeRadioGroup);
        textInputLayout = findViewById(R.id.textInputLayout);
        textInput = findViewById(R.id.textInput);
        sendTextButton = findViewById(R.id.sendTextButton);
        speedSeekBar = findViewById(R.id.speedSeekBar);
        speedValueText = findViewById(R.id.speedValueText);
        canvasControls = findViewById(R.id.canvasControls);
        clearCanvasButton = findViewById(R.id.clearCanvasButton);
        fillRandomButton = findViewById(R.id.fillRandomButton);
        
        // Обработчик переключения режимов
        modeRadioGroup.setOnCheckedChangeListener(new RadioGroup.OnCheckedChangeListener() {
            @Override
            public void onCheckedChanged(RadioGroup group, int checkedId) {
                if (checkedId == R.id.radioPixelMode) {
                    modelServer.setTransmissionMode(ModelServer.TransmissionMode.PIXEL_BY_PIXEL);
                    textInputLayout.setVisibility(View.GONE);
                    canvasControls.setVisibility(View.GONE);
                } else if (checkedId == R.id.radioTextMode) {
                    modelServer.setTransmissionMode(ModelServer.TransmissionMode.TEXT);
                    textInputLayout.setVisibility(View.VISIBLE);
                    canvasControls.setVisibility(View.GONE);
                } else if (checkedId == R.id.radioCanvasMode) {
                    modelServer.setTransmissionMode(ModelServer.TransmissionMode.FULL_CANVAS);
                    textInputLayout.setVisibility(View.GONE);
                    canvasControls.setVisibility(View.VISIBLE);
                }
            }
        });
        
        // Отправка текста
        sendTextButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                String text = textInput.getText().toString();
                if (!text.isEmpty()) {
                    modelServer.setTextToTransmit(text);
                }
            }
        });
        
        // Регулировка скорости обновления
        speedSeekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar seekBar, int progress, boolean fromUser) {
                // Прогресс от 0 до 190, преобразуем в задержку от 200мс до 10мс
                int speedMs = 200 - progress;
                modelServer.setUpdateSpeed(speedMs);
                speedValueText.setText(speedMs + "ms");
            }
            
            @Override
            public void onStartTrackingTouch(SeekBar seekBar) {}
            
            @Override
            public void onStopTrackingTouch(SeekBar seekBar) {}
        });
        
        // Очистка холста
        clearCanvasButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                modelServer.clearCanvas();
            }
        });
        
        // Заполнение холста случайными цветами
        fillRandomButton.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Random random = new Random();
                for (int x = 0; x < ModelServer.CANVAS_SIZE; x++) {
                    for (int y = 0; y < ModelServer.CANVAS_SIZE; y++) {
                        int color = Color.argb(255, random.nextInt(256), random.nextInt(256), random.nextInt(256));
                        modelServer.setCanvasPixel(x, y, color);
                    }
                }
            }
        });
        
        // Инициализация значения скорости
        speedValueText.setText(modelServer.getUpdateSpeed() + "ms");
    }
}