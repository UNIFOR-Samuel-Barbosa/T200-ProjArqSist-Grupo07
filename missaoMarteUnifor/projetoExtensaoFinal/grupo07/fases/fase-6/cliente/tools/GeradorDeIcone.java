import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Gera o ícone do aplicativo Android (mipmap-*dpi/ic_launcher.png) por código: planeta vermelho sobre fundo
 * roxo e uma nave. Sem arquivos de terceiros.
 *
 * Uso, na raiz do cliente:  java tools/GeradorDeIcone.java
 */
public class GeradorDeIcone {
    private static final int[][] TAMANHOS = {{48, 0}, {72, 1}, {96, 2}, {144, 3}, {192, 4}};
    private static final String[] PASTAS = {"mdpi", "hdpi", "xhdpi", "xxhdpi", "xxxhdpi"};

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        for (int[] t : TAMANHOS) {
            File pasta = new File("android/src/main/res/mipmap-" + PASTAS[t[1]]);
            pasta.mkdirs();
            ImageIO.write(desenhar(t[0]), "png", new File(pasta, "ic_launcher.png"));
        }
        System.out.println("Ícones gerados em android/src/main/res");
    }

    private static BufferedImage desenhar(int tamanho) {
        BufferedImage imagem = new BufferedImage(tamanho, tamanho, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = imagem.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        float u = tamanho / 100f;

        g.setPaint(new GradientPaint(0, 0, new Color(0x2B1B4E), 0, tamanho, new Color(0x6A3FA0)));
        g.fill(new java.awt.geom.RoundRectangle2D.Float(0, 0, tamanho, tamanho, 22 * u, 22 * u));

        g.setColor(new Color(255, 255, 255, 200));
        for (float[] e : new float[][] {{14, 18, 2}, {80, 14, 2.4f}, {70, 40, 1.6f}, {22, 52, 1.8f}, {88, 66, 1.6f}}) {
            g.fill(new Ellipse2D.Float((e[0] - e[2]) * u, (e[1] - e[2]) * u, e[2] * 2 * u, e[2] * 2 * u));
        }

        g.setPaint(new GradientPaint(0, 52 * u, new Color(0xE8683F), 0, 100 * u, new Color(0xA2381F)));
        g.fill(new Ellipse2D.Float(18 * u, 56 * u, 64 * u, 64 * u));
        g.setColor(new Color(0, 0, 0, 40));
        g.fill(new Ellipse2D.Float(36 * u, 68 * u, 12 * u, 8 * u));
        g.fill(new Ellipse2D.Float(58 * u, 78 * u, 9 * u, 6 * u));

        Path2D nave = new Path2D.Float();
        nave.moveTo(50 * u, 16 * u);
        nave.lineTo(61 * u, 46 * u);
        nave.lineTo(72 * u, 56 * u);
        nave.lineTo(58 * u, 53 * u);
        nave.lineTo(58 * u, 60 * u);
        nave.lineTo(42 * u, 60 * u);
        nave.lineTo(42 * u, 53 * u);
        nave.lineTo(28 * u, 56 * u);
        nave.lineTo(39 * u, 46 * u);
        nave.closePath();
        g.setColor(new Color(0xFDF7FF));
        g.fill(nave);
        g.setColor(new Color(0xB07CC6));
        g.setStroke(new BasicStroke(1.6f * u));
        g.draw(nave);
        g.setColor(new Color(0x5FD0C0));
        g.fill(new Ellipse2D.Float(45 * u, 34 * u, 10 * u, 12 * u));
        g.setColor(new Color(0xFFB347));
        g.fill(new Ellipse2D.Float(46 * u, 61 * u, 8 * u, 12 * u));
        g.dispose();
        return imagem;
    }
}
