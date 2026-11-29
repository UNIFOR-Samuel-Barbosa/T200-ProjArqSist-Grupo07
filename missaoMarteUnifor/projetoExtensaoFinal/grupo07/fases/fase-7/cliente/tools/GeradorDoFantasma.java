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
 * Gera core/assets/imagens/fantasma.png: faixa de 2 quadros de 64x64 (corpo opaco e corpo "piscando", meio
 * transparente, que sugere o teleporte), por código, sem arquivos de terceiros. As dimensões precisam bater
 * com Imagem.FANTASMA (RecursosCatalogoTest confere).
 *
 * Uso, na raiz do cliente:  java tools/GeradorDoFantasma.java
 */
public class GeradorDoFantasma {
    private static final int Q = 64;

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        BufferedImage faixa = new BufferedImage(Q * 2, Q, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = faixa.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        quadro(g, 0, 255, true);
        quadro(g, Q, 140, false);
        g.dispose();
        File destino = new File("core/assets/imagens/fantasma.png");
        destino.getParentFile().mkdirs();
        ImageIO.write(faixa, "png", destino);
        System.out.println("Gerado " + destino);
    }

    private static Color cor(int rgb, int alfa) {
        return new Color((rgb >> 16) & 0xFF, (rgb >> 8) & 0xFF, rgb & 0xFF, alfa);
    }

    private static void quadro(Graphics2D g, int x0, int alfa, boolean olhosAcesos) {
        g.translate(x0, 0);
        // brilho em volta, para destacar no fundo escuro
        g.setColor(cor(0xB388FF, alfa / 5));
        g.fill(new Ellipse2D.Float(4, 4, 56, 56));
        // corpo: cabeça redonda e barra ondulada embaixo
        Path2D corpo = new Path2D.Float();
        corpo.moveTo(12, 56);
        corpo.lineTo(12, 30);
        corpo.curveTo(12, 6, 52, 6, 52, 30);
        corpo.lineTo(52, 56);
        corpo.curveTo(48, 50, 44, 50, 40, 56);
        corpo.curveTo(36, 50, 32, 50, 28, 56);
        corpo.curveTo(24, 50, 20, 50, 16, 56);
        corpo.closePath();
        g.setPaint(new GradientPaint(0, 8, cor(0xF3E9FF, alfa), 0, 58, cor(0xB48CF0, alfa)));
        g.fill(corpo);
        g.setColor(cor(0x6C3FB0, alfa));
        g.setStroke(new BasicStroke(2f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.draw(corpo);
        // olhos
        g.setColor(cor(0x2A1450, alfa));
        g.fill(new Ellipse2D.Float(20, 24, 10, 13));
        g.fill(new Ellipse2D.Float(34, 24, 10, 13));
        g.setColor(olhosAcesos ? cor(0xFFE066, alfa) : cor(0xFFFFFF, alfa));
        g.fill(new Ellipse2D.Float(23, 27, 4, 5));
        g.fill(new Ellipse2D.Float(37, 27, 4, 5));
        // boca surpresa
        g.setColor(cor(0x2A1450, alfa));
        g.fill(new Ellipse2D.Float(28, 41, 8, 8));
        // faíscas de teleporte
        g.setColor(cor(0x7DF9FF, alfa));
        g.setStroke(new BasicStroke(1.6f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(6, 10, 6, 18);
        g.drawLine(2, 14, 10, 14);
        g.drawLine(57, 44, 57, 52);
        g.drawLine(53, 48, 61, 48);
        g.translate(-x0, 0);
    }
}
