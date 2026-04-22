package com.uialert.binarytranslator.client;

import android.graphics.Canvas;
import android.graphics.Color;
import android.graphics.Paint;
import android.util.Log;

import com.uialert.binarytranslator.Pixel;

public class RenderClient {
    Paint paint;
    
    // Размер холста для отображения 64x64
    private static final int CANVAS_DISPLAY_SIZE = 64;
    private float cellSize = 1;

    public RenderClient() {
        paint = new Paint();
        paint.setColor(Color.WHITE);
    }


    public void draw(Canvas canvas, ModelClient modelClient) {
        try {
            // Очищаем экран черным цветом
            canvas.drawColor(Color.BLACK);
            
            // Получаем принятый холст 64x64
            Pixel[][] receivedCanvas = modelClient.getReceivedCanvas();
            
            if (receivedCanvas != null && receivedCanvas.length > 0) {
                // Вычисляем размер ячейки для масштабирования на весь экран
                int minDimension = Math.min(canvas.getWidth(), canvas.getHeight());
                cellSize = minDimension / (float) CANVAS_DISPLAY_SIZE;
                
                // Рисуем каждый пиксель холста
                for (int x = 0; x < CANVAS_DISPLAY_SIZE; x++) {
                    for (int y = 0; y < CANVAS_DISPLAY_SIZE; y++) {
                        Pixel pixel = receivedCanvas[x][y];
                        if (pixel != null) {
                            paint.setColor(pixel.getColor());
                            canvas.drawRect(
                                x * cellSize,
                                y * cellSize,
                                (x + 1) * cellSize,
                                (y + 1) * cellSize,
                                paint
                            );
                        }
                    }
                }
            }
            
            // Также рисуем полученные пиксели (для обратной совместимости)
            paint.setColor(Color.WHITE);
            for (Pixel pixel : modelClient.getPixelArrayList()) {
                float displayX = pixel.getX() * cellSize;
                float displayY = pixel.getY() * cellSize;
                canvas.drawPoint(displayX, displayY, paint);
            }
            
        } catch (Exception e) {
            Log.e("RenderClient", "Error drawing: " + e.getMessage());
        }
    }
}
