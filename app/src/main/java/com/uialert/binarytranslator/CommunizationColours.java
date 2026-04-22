package com.uialert.binarytranslator;

import android.graphics.Color;

public class CommunizationColours {
    // Control colors - яркие, легко различимые цвета
    public static int broadcastX = Color.parseColor("#00FFFF"); // Cyan - маркер X координаты
    public static int broadcastY = Color.parseColor("#FF00FF"); // Magenta - маркер Y координаты
    public static int broadcastColor = Color.parseColor("#FFFF00"); // Yellow - маркер цвета пикселя
    public static int broadcastText = Color.parseColor("#00FF00"); // Green - маркер текстового режима
    public static int broadcastPixel = Color.parseColor("#FFA500"); // Orange - маркер пиксельного режима
    
    // Data colors - цвета для передачи битов (0 и 1)
    public static int broadcast0 = Color.parseColor("#1a1aff"); // Синий - 0
    public static int broadcast1 = Color.parseColor("#ff1a1a"); // Красный - 1
    
    // Null/sync color - черный для синхронизации
    public static int broadcastNull = Color.parseColor("#050505");
    
    // Цвета для калибровки (помогают учесть искажения)
    public static int calibrationWhite = Color.parseColor("#FFFFFF");
    public static int calibrationGray = Color.parseColor("#808080");
    
    // Допуск для распознавания цветов (учитывает искажения от камеры и освещения)
    public static int colorTolerance = 80000;
}
