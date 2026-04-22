package com.uialert.binarytranslator.client;

import android.annotation.SuppressLint;
import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.media.Image;
import android.util.Log;
import android.util.Size;

import androidx.annotation.NonNull;
import androidx.camera.core.CameraSelector;
import androidx.camera.core.ImageAnalysis;
import androidx.camera.core.ImageProxy;
import androidx.camera.lifecycle.ProcessCameraProvider;
import androidx.core.content.ContextCompat;
import androidx.lifecycle.Lifecycle;
import androidx.lifecycle.LifecycleOwner;

import com.google.common.util.concurrent.ListenableFuture;
import com.uialert.binarytranslator.CommunizationColours;
import com.uialert.binarytranslator.Pixel;

import java.util.ArrayList;
import java.util.LinkedList;
import java.util.Queue;
import java.util.concurrent.ExecutionException;

public class ModelClient {

    ListenableFuture<ProcessCameraProvider> cameraProviderFuture;
    YUVtoRGB translator = new YUVtoRGB();
    Bitmap bitmapR;

    Queue<Integer> decodeColor = new LinkedList<>();

    ArrayList<Pixel> pixelArrayList = new ArrayList<>();
    
    // Холст 64x64 для отображения полученных данных
    public static final int CANVAS_SIZE = 64;
    private Pixel[][] receivedCanvas = new Pixel[CANVAS_SIZE][CANVAS_SIZE];
    
    // Переменные для декодирования
    int flagBroadCast = 0;
    int x = 0;
    int y = 0;
    String binary = "";
    int flag = 0;
    
    // Режимы приема
    enum ReceiveMode {
        PIXEL_BY_PIXEL,
        TEXT,
        FULL_CANVAS,
        UNKNOWN
    }
    private ReceiveMode currentReceiveMode = ReceiveMode.UNKNOWN;
    
    // Для сбора текста
    private StringBuilder receivedText = new StringBuilder();
    
    // Калибровка цветов (для учета искажений)
    private int[] colorHistory = new int[10];
    private int colorHistoryIndex = 0;
    private boolean calibrated = false;
    
    // Динамический допуск для распознавания цветов
    private int dynamicTolerance = CommunizationColours.colorTolerance;

    public ModelClient(Context context, LifecycleOwner lifecycle) {
        // Инициализация холста
        for (int i = 0; i < CANVAS_SIZE; i++) {
            for (int j = 0; j < CANVAS_SIZE; j++) {
                receivedCanvas[i][j] = new Pixel(i, j, Color.BLACK);
            }
        }

        cameraProviderFuture = ProcessCameraProvider.getInstance(context);
        cameraProviderFuture.addListener(new Runnable() {
            @Override
            public void run() {
                try {
                    ProcessCameraProvider cameraProvider = cameraProviderFuture.get();

                    ImageAnalysis imageAnalysis = new ImageAnalysis.Builder()
                            .setTargetResolution(new Size(16, 16))  // Увеличили разрешение для лучшей точности
                            .setBackpressureStrategy(ImageAnalysis.STRATEGY_KEEP_ONLY_LATEST)
                            .build();

                    CameraSelector cameraSelector = new CameraSelector.Builder()
                            .requireLensFacing(CameraSelector.LENS_FACING_BACK)
                            .build();

                    imageAnalysis.setAnalyzer(ContextCompat.getMainExecutor(context),
                            new ImageAnalysis.Analyzer() {
                                @Override
                                public void analyze(@NonNull ImageProxy image) {
                                    @SuppressLint("UnsafeOptInUsageError") Image img = image.getImage();
                                    if (img != null) {
                                        Bitmap bitmap = translator.translateYUV(img, context);

                                        // Берем среднее значение цвета из центральной области для надежности
                                        int centerColor = getAverageCenterColor(bitmap, 4);
                                        decodeColor.add(centerColor);

                                        image.close();
                                    }
                                }
                            });

                    cameraProvider.bindToLifecycle(lifecycle, cameraSelector, imageAnalysis);

                } catch (ExecutionException e) {
                    e.printStackTrace();
                } catch (InterruptedException e) {
                    e.printStackTrace();
                }
            }
        }, ContextCompat.getMainExecutor(context));

    }
    
    // Получение среднего цвета из центральной области (устойчивость к шуму)
    private int getAverageCenterColor(Bitmap bitmap, int sampleSize) {
        int centerX = bitmap.getWidth() / 2;
        int centerY = bitmap.getHeight() / 2;
        int halfSample = sampleSize / 2;
        
        int totalR = 0, totalG = 0, totalB = 0;
        int count = 0;
        
        for (int dx = -halfSample; dx <= halfSample; dx++) {
            for (int dy = -halfSample; dy <= halfSample; dy++) {
                int x = Math.max(0, Math.min(centerX + dx, bitmap.getWidth() - 1));
                int y = Math.max(0, Math.min(centerY + dy, bitmap.getHeight() - 1));
                int color = bitmap.getPixel(x, y);
                
                totalR += Color.red(color);
                totalG += Color.green(color);
                totalB += Color.blue(color);
                count++;
            }
        }
        
        return Color.rgb(totalR / count, totalG / count, totalB / count);
    }
    
    // Распознавание цвета с учетом искажений (использует расстояние в RGB пространстве)
    private int recognizeColor(int detectedColor) {
        // Добавляем в историю для калибровки
        colorHistory[colorHistoryIndex++ % colorHistory.length] = detectedColor;
        
        if (!calibrated && colorHistoryIndex >= colorHistory.length) {
            calibrated = true;
            // Можно добавить авто-калибровку здесь
        }
        
        // Находим ближайший известный цвет
        int minDistance = Integer.MAX_VALUE;
        int recognizedColor = CommunizationColours.broadcastNull;
        
        int[] knownColors = {
            CommunizationColours.broadcastX,
            CommunizationColours.broadcastY,
            CommunizationColours.broadcast0,
            CommunizationColours.broadcast1,
            CommunizationColours.broadcastColor,
            CommunizationColours.broadcastText,
            CommunizationColours.broadcastPixel,
            CommunizationColours.broadcastNull
        };
        
        for (int knownColor : knownColors) {
            int distance = colorDistance(detectedColor, knownColor);
            if (distance < minDistance) {
                minDistance = distance;
                recognizedColor = knownColor;
            }
        }
        
        // Если расстояние слишком большое, считаем это шумом
        if (minDistance > dynamicTolerance) {
            return CommunizationColours.broadcastNull;
        }
        
        return recognizedColor;
    }
    
    // Вычисление расстояния между цветами в RGB пространстве
    private int colorDistance(int color1, int color2) {
        int r1 = Color.red(color1);
        int g1 = Color.green(color1);
        int b1 = Color.blue(color1);
        
        int r2 = Color.red(color2);
        int g2 = Color.green(color2);
        int b2 = Color.blue(color2);
        
        // Евклидово расстояние (без квадратного корня для производительности)
        int dr = r1 - r2;
        int dg = g1 - g2;
        int db = b1 - b2;
        
        return dr * dr + dg * dg + db * db;
    }

    public void update(Context context) {
        if (decodeColor.size() < 1) {
            return;
        }
        int rawColor = decodeColor.remove();
        int color = recognizeColor(rawColor);  // Распознаем цвет с учетом искажений

        // Сброс флага при получении Null (синхронизация)
        if (color == CommunizationColours.broadcastNull) {
            flag = 0;
            return;
        }

        // Проверка на маркер X координаты
        if (color == CommunizationColours.broadcastX) {
            if (flagBroadCast == CommunizationColours.broadcastY) {
                // Завершили получение Y, теперь получаем X
                flagBroadCast = CommunizationColours.broadcastX;
                x = binaryStringToInt(binary);
                binary = "";
            } else {
                flagBroadCast = CommunizationColours.broadcastX;
            }
            Log.d("ModelClient", "Detected X marker");
            return;
        }
        
        // Проверка на маркер Y координаты
        if (color == CommunizationColours.broadcastY) {
            if (flagBroadCast == CommunizationColours.broadcastX) {
                // Завершили получение X, теперь получаем Y
                flagBroadCast = CommunizationColours.broadcastY;
                y = binaryStringToInt(binary);
                binary = "";
            }
            Log.d("ModelClient", "Detected Y marker");
            return;
        }
        
        // Проверка на маркер цвета
        if (color == CommunizationColours.broadcastColor) {
            // После получения цвета создаем пиксель
            if (flagBroadCast == CommunizationColours.broadcastY || 
                flagBroadCast == CommunizationColours.broadcastX) {
                int pixelColor = binaryStringToInt(binary);
                pixelArrayList.add(new Pixel(x, y, pixelColor));
                
                // Обновляем холст если координаты в пределах 64x64
                if (x < CANVAS_SIZE && y < CANVAS_SIZE) {
                    receivedCanvas[x][y] = new Pixel(x, y, pixelColor);
                }
                
                Log.d("ModelClient", "Received pixel at (" + x + ", " + y + ") color: " + pixelColor);
                binary = "";
            }
            return;
        }
        
        // Проверка на текстовый режим
        if (color == CommunizationColours.broadcastText) {
            currentReceiveMode = ReceiveMode.TEXT;
            flagBroadCast = CommunizationColours.broadcastText;
            Log.d("ModelClient", "Text mode detected");
            return;
        }
        
        // Проверка на пиксельный режим (холст 64x64)
        if (color == CommunizationColours.broadcastPixel) {
            currentReceiveMode = ReceiveMode.FULL_CANVAS;
            flagBroadCast = CommunizationColours.broadcastPixel;
            Log.d("ModelClient", "Canvas mode detected");
            return;
        }

        // Обработка битов данных (0 и 1)
        if (color == CommunizationColours.broadcast0) {
            if (flag != CommunizationColours.broadcast0) {
                binary = binary + "0";
                flag = CommunizationColours.broadcast0;
                Log.d("ModelClient", "Bit 0: " + binary);
            }
            return;
        }
        
        if (color == CommunizationColours.broadcast1) {
            if (flag != CommunizationColours.broadcast1) {
                binary = binary + "1";
                flag = CommunizationColours.broadcast1;
                Log.d("ModelClient", "Bit 1: " + binary);
            }
            return;
        }
    }

    int binaryStringToInt(String binaryString) {
        if (binaryString == null || binaryString.isEmpty()) {
            return 0;
        }
        
        double convertedDouble = 0;

        for (int i = 0; i < binaryString.length(); i++) {
            if (binaryString.charAt(i) == '1') {
                int len = binaryString.length() - 1 - i;
                convertedDouble += Math.pow(2, len);
            }
        }
        return (int) convertedDouble;
    }

    public ArrayList<Pixel> getPixelArrayList() {
        return pixelArrayList;
    }
    
    public Pixel[][] getReceivedCanvas() {
        return receivedCanvas;
    }
    
    public String getReceivedText() {
        return receivedText.toString();
    }
    
    public void clearReceivedData() {
        pixelArrayList.clear();
        receivedText.setLength(0);
        for (int i = 0; i < CANVAS_SIZE; i++) {
            for (int j = 0; j < CANVAS_SIZE; j++) {
                receivedCanvas[i][j] = new Pixel(i, j, Color.BLACK);
            }
        }
    }
}
