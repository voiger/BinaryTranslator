package com.uialert.binarytranslator.server;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.view.Display;

import com.uialert.binarytranslator.CommunizationColours;
import com.uialert.binarytranslator.Pixel;
import com.uialert.binarytranslator.SizeDisplay;

import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Queue;

public class ModelServer {
    Bitmap bitmap;
    int color;
    Queue<Integer> queueColor = new LinkedList<>();
    ArrayList<Pixel> pixels = new ArrayList<>();
    
    // Холст 64x64 пикселя
    public static final int CANVAS_SIZE = 64;
    
    // Режимы передачи
    public enum TransmissionMode {
        PIXEL_BY_PIXEL,  // Передача по одному пикселю
        TEXT,           // Передача текста
        FULL_CANVAS     // Передача всего холста 64x64
    }
    
    private TransmissionMode currentMode = TransmissionMode.PIXEL_BY_PIXEL;
    private String textToTransmit = "";
    private int textIndex = 0;
    private Pixel[][] canvas64x64 = new Pixel[CANVAS_SIZE][CANVAS_SIZE];
    private int canvasX = 0;
    private int canvasY = 0;
    
    // Скорость обновления (мс между кадрами)
    private int updateSpeedMs = 50; // По умолчанию 50мс (20 FPS)
    private long lastUpdateTime = 0;

    public ModelServer(Context context) {
        // Инициализируем холст 64x64 черным цветом
        for (int x = 0; x < CANVAS_SIZE; x++) {
            for (int y = 0; y < CANVAS_SIZE; y++) {
                canvas64x64[x][y] = new Pixel(x, y, Color.BLACK);
            }
        }
        
        // Загружаем изображение для режима pixel-by-pixel
        try {
            bitmap = android.graphics.BitmapFactory.decodeResource(context.getResources(), 
                context.getResources().getIdentifier("neeeeeoooon", "drawable", context.getPackageName()));
            if (bitmap != null) {
                bitmap = Bitmap.createScaledBitmap(bitmap, SizeDisplay.x, SizeDisplay.y, false);
                for (int y = 0; y < bitmap.getHeight(); y++) {
                    for (int x = 0; x < bitmap.getWidth(); x++) {
                        pixels.add(new Pixel(x, y, bitmap.getPixel(x, y)));
                    }
                }
            }
        } catch (Exception e) {
            e.printStackTrace();
        }
    }

    void update(Context context) {
        // Контроль скорости обновления
        long currentTime = System.currentTimeMillis();
        if (currentTime - lastUpdateTime < updateSpeedMs) {
            return;
        }
        lastUpdateTime = currentTime;
        
        if (queueColor.size() > 200) {
            return;
        }
        
        switch (currentMode) {
            case PIXEL_BY_PIXEL:
                updatePixelByPixel();
                break;
            case TEXT:
                updateTextTransmission();
                break;
            case FULL_CANVAS:
                updateCanvasTransmission();
                break;
        }
    }
    
    private void updatePixelByPixel() {
        if (pixels.isEmpty()) {
            return;
        }
        
        Pixel pixel = pixels.get(0);
        pixels.remove(0);
        
        // Отправляем маркер X координаты
        queueColor.add(CommunizationColours.broadcastX);
        sendBinary(Integer.toBinaryString(pixel.getX()));
        
        // Отправляем маркер Y координаты  
        queueColor.add(CommunizationColours.broadcastY);
        sendBinary(Integer.toBinaryString(pixel.getY()));
        
        // Отправляем маркер цвета и сам цвет
        queueColor.add(CommunizationColours.broadcastColor);
        sendBinary(Integer.toBinaryString(pixel.getColor()));
    }
    
    private void updateTextTransmission() {
        if (textToTransmit.isEmpty() || textIndex >= textToTransmit.length()) {
            return;
        }
        
        // Отправляем маркер текстового режима
        queueColor.add(CommunizationColours.broadcastText);
        
        // Отправляем символ как binary
        char ch = textToTransmit.charAt(textIndex);
        queueColor.add(CommunizationColours.broadcastX); // Маркер начала данных
        sendBinary(Integer.toBinaryString(ch));
        
        textIndex++;
    }
    
    private void updateCanvasTransmission() {
        if (canvasX >= CANVAS_SIZE) {
            canvasX = 0;
            canvasY++;
            if (canvasY >= CANVAS_SIZE) {
                canvasY = 0; // Циклическая передача
            }
        }
        
        Pixel pixel = canvas64x64[canvasX][canvasY];
        
        // Маркер пиксельного режима
        queueColor.add(CommunizationColours.broadcastPixel);
        
        // X координата (6 бит достаточно для 64)
        queueColor.add(CommunizationColours.broadcastX);
        sendBinary(String.format("%6s", Integer.toBinaryString(canvasX)).replace(' ', '0'));
        
        // Y координата
        queueColor.add(CommunizationColours.broadcastY);
        sendBinary(String.format("%6s", Integer.toBinaryString(canvasY)).replace(' ', '0'));
        
        // Цвет пикселя
        queueColor.add(CommunizationColours.broadcastColor);
        sendBinary(Integer.toBinaryString(pixel.getColor()));
        
        canvasX++;
    }
    
    private void sendBinary(String binary) {
        for (int i = 0; i < binary.length(); i++) {
            if (binary.charAt(i) == '1') {
                queueColor.add(CommunizationColours.broadcast1);
            } else {
                queueColor.add(CommunizationColours.broadcast0);
            }
            queueColor.add(CommunizationColours.broadcastNull);
        }
    }

    public int getColor() {
        if (queueColor.isEmpty()) {
            return CommunizationColours.broadcastNull;
        }
        return queueColor.remove();
    }
    
    // Методы для управления режимом передачи
    public void setTransmissionMode(TransmissionMode mode) {
        this.currentMode = mode;
    }
    
    public void setTextToTransmit(String text) {
        this.textToTransmit = text;
        this.textIndex = 0;
        this.currentMode = TransmissionMode.TEXT;
    }
    
    public void setCanvasPixel(int x, int y, int color) {
        if (x >= 0 && x < CANVAS_SIZE && y >= 0 && y < CANVAS_SIZE) {
            canvas64x64[x][y] = new Pixel(x, y, color);
        }
    }
    
    public void clearCanvas() {
        for (int x = 0; x < CANVAS_SIZE; x++) {
            for (int y = 0; y < CANVAS_SIZE; y++) {
                canvas64x64[x][y] = new Pixel(x, y, Color.BLACK);
            }
        }
    }
    
    public void setUpdateSpeed(int speedMs) {
        this.updateSpeedMs = Math.max(10, speedMs); // Минимум 10мс
    }
    
    public int getUpdateSpeed() {
        return updateSpeedMs;
    }
}
