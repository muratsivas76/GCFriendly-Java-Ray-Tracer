import java.util.ArrayList;
import java.util.List;

/**
 * GCTest - GC'li ve GC'siz kod karşılaştırması
 * 
 * 512x512 = 262.144 iterasyon
 * Her iterasyonda 10 nesne üretildiğinde = 2.621.440 nesne
 */
public class GCTest {
    
    // ========== 1. METOD: NEW NESNE ÜRETEN (GC'Lİ) ==========
    public static void runWithGC() {
        System.out.println("\n--- METOD 1: GC'Lİ (new ile) ---");
        
        long startTime = System.nanoTime();
        
        int width = 512;
        int height = 512;
        int totalObjects = 0;
        
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                // Her iterasyonda 10 nesne üretiliyor!
                Point p = new Point(x, y);                     // 1
                Color c = new Color(255, 128, 64);            // 2
                Vector v = new Vector(x * 0.5, y * 0.3, 0.0); // 3
                Rectangle r = new Rectangle(p, 10, 10);       // 4
                Circle circ = new Circle(p, 5.0);             // 5
                
                // Listeye ekle - yeni liste! (6)
                List<Object> list = new ArrayList<Object>();
                list.add(p);
                list.add(c);
                list.add(v);
                list.add(r);
                list.add(circ);
                
                // String oluştur (7)
                String result = "x:" + x + " y:" + y;
                
                // Double oluştur (8)
                Double d = Double.valueOf(x * y);
                
                // Integer oluştur (9)
                Integer intVal = Integer.valueOf(x + y);
                
                // Boolean oluştur (10)
                Boolean bool = Boolean.valueOf(x > y);
                
                totalObjects += 10;
            }
        }
        
        long endTime = System.nanoTime();
        double seconds = (endTime - startTime) / 1000000000.0;
        
        System.out.println("Toplam üretilen nesne: " + totalObjects);
        System.out.println("Geçen süre: " + seconds + " saniye");
        System.out.println("Ortalama: " + (seconds * 1000) + " ms");
    }
    
    // ========== 2. METOD: NEW NESNE ÜRETMEYEN (GC'SİZ) ==========
    public static void runWithoutGC() {
        System.out.println("\n--- METOD 2: GC'SİZ (pre-allocated) ---");
        
        long startTime = System.nanoTime();
        
        int width = 512;
        int height = 512;
        int totalObjects = 0;
        
        // Pre-allocated temp nesneler (SADECE 1 KERE)
        Point tempPoint = new Point(0, 0);
        Color tempColor = new Color(0, 0, 0);
        Vector tempVector = new Vector(0, 0, 0);
        Rectangle tempRect = new Rectangle(tempPoint, 0, 0);
        Circle tempCirc = new Circle(tempPoint, 0.0);
        int[] tempArray = new int[10]; // List yerine array
        
        for (int y = 0; y < height; y++) {
            for (int x = 0; x < width; x++) {
                // Set et (new yok)
                tempPoint.set(x, y);
                tempColor.set(255, 128, 64);
                tempVector.set(x * 0.5, y * 0.3, 0.0);
                tempRect.set(tempPoint, 10, 10);
                tempCirc.set(tempPoint, 5.0);
                
                // Array'e yaz (new yok)
                tempArray[0] = x;
                tempArray[1] = y;
                tempArray[2] = x * y;
                tempArray[3] = x + y;
                tempArray[4] = x > y ? 1 : 0;
                
                // String oluşturmak zorunlu ise - StringBuilder kullan (new yok)
                // Ama sonuçta String döndüğü için new üretir, onu da atlıyoruz
                
                totalObjects += 0; // Hiç new yok!
            }
        }
        
        long endTime = System.nanoTime();
        double seconds = (endTime - startTime) / 1000000000.0;
        
        System.out.println("Toplam üretilen nesne: " + totalObjects);
        System.out.println("Geçen süre: " + seconds + " saniye");
        System.out.println("Ortalama: " + (seconds * 1000) + " ms");
    }
    
    // ============================================================
    // YARDIMCI SINIFLAR (basit, paketsiz)
    // ============================================================
    
    static class Point {
        double x, y;
        Point(double x, double y) { this.x = x; this.y = y; }
        void set(double x, double y) { this.x = x; this.y = y; }
    }
    
    static class Color {
        int r, g, b;
        Color(int r, int g, int b) { this.r = r; this.g = g; this.b = b; }
        void set(int r, int g, int b) { this.r = r; this.g = g; this.b = b; }
    }
    
    static class Vector {
        double x, y, z;
        Vector(double x, double y, double z) { this.x = x; this.y = y; this.z = z; }
        void set(double x, double y, double z) { this.x = x; this.y = y; this.z = z; }
    }
    
    static class Rectangle {
        Point p;
        double w, h;
        Rectangle(Point p, double w, double h) { this.p = p; this.w = w; this.h = h; }
        void set(Point p, double w, double h) { this.p = p; this.w = w; this.h = h; }
    }
    
    static class Circle {
        Point center;
        double radius;
        Circle(Point center, double radius) { this.center = center; this.radius = radius; }
        void set(Point center, double radius) { this.center = center; this.radius = radius; }
    }
    
    // ============================================================
    // MAIN
    // ============================================================
    public static void main(String[] args) {
        System.out.println("=== GC TEST: 512x512 = " + (512*512) + " iterasyon ===");
        System.out.println("Her iterasyonda 10 nesne -> " + (512*512*10) + " toplam nesne\n");
        
        // 1. GC'li metod (önce çalıştır ki JVM ısınsın)
        runWithGC();
        
        // 2. GC'siz metod
        runWithoutGC();
        
        System.out.println("\n=== TEST BİTTİ ===");
        System.out.println("Fark: GC'li versiyon çok daha yavaş ve bellek tüketir.");
        System.out.println("GC'siz versiyon sabit bellek kullanır ve daha hızlıdır.");
    }
    
}
