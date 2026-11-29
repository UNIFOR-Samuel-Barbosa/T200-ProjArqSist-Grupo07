import javax.imageio.ImageIO;
import java.awt.BasicStroke;
import java.awt.Color;
import java.awt.GradientPaint;
import java.awt.Graphics2D;
import java.awt.RenderingHints;
import java.awt.geom.Ellipse2D;
import java.awt.geom.Path2D;
import java.awt.geom.RoundRectangle2D;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * Gera core/assets/imagens/sentinela.png: faixa de 2 quadros de 64x64 (olho aceso e olho fraco), por código,
 * sem arquivos de terceiros. As dimensões precisam bater com Imagem.SENTINELA (RecursosCatalogoTest confere).
 *
 * Uso, na raiz do cliente:  java tools/GeradorDaSentinela.java
 */
public class GeradorDaSentinela {
    private static final int Q = 64;

    public static void main(String[] args) throws Exception {
        System.setProperty("java.awt.headless", "true");
        BufferedImage faixa = new BufferedImage(Q * 2, Q, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = faixa.createGraphics();
        g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
        quadro(g, 0, true);
        quadro(g, Q, false);
        g.dispose();
        File destino = new File("core/assets/imagens/sentinela.png");
        destino.getParentFile().mkdirs();
        ImageIO.write(faixa, "png", destino);
        System.out.println("Gerado " + destino);
    }

    private static void quadro(Graphics2D g, int x0, boolean olhoAceso) {
        g.translate(x0, 0);
        // sombra no chão
        g.setColor(new Color(0, 0, 0, 45));
        g.fill(new Ellipse2D.Float(12, 52, 40, 7));
        // antenas
        g.setColor(new Color(0x7A5FA8));
        g.setStroke(new BasicStroke(2.4f, BasicStroke.CAP_ROUND, BasicStroke.JOIN_ROUND));
        g.drawLine(22, 22, 17, 11);
        g.drawLine(42, 22, 47, 11);
        g.setColor(olhoAceso ? new Color(0xFFD35C) : new Color(0xD9B24A));
        g.fill(new Ellipse2D.Float(13.5f, 7, 7, 7));
        g.fill(new Ellipse2D.Float(43.5f, 7, 7, 7));
        // corpo em formato de disco
        g.setPaint(new GradientPaint(0, 20, new Color(0x7FD8C8), 0, 52, new Color(0x3E9C94)));
        g.fill(new Ellipse2D.Float(6, 24, 52, 28));
        g.setColor(new Color(0x2C6F6B));
        g.setStroke(new BasicStroke(1.8f));
        g.draw(new Ellipse2D.Float(6, 24, 52, 28));
        // cúpula
        g.setPaint(new GradientPaint(0, 14, new Color(0xE9FBF6), 0, 34, new Color(0xA7E6DA)));
        Path2D cupula = new Path2D.Float();
        cupula.moveTo(18, 32);
        cupula.curveTo(18, 14, 46, 14, 46, 32);
        cupula.closePath();
        g.fill(cupula);
        g.setColor(new Color(0x2C6F6B));
        g.draw(cupula);
        // olho
        g.setColor(olhoAceso ? new Color(0xFF4D6D) : new Color(0xB83A55));
        g.fill(new Ellipse2D.Float(26, 21, 12, 11));
        g.setColor(new Color(0xFFFFFF));
        g.fill(new Ellipse2D.Float(30, 23, 4, 4));
        // luzes da borda
        for (int i = 0; i < 4; i++) {
            g.setColor(olhoAceso == (i % 2 == 0) ? new Color(0xFFE88A) : new Color(0x5B8F8A));
            g.fill(new Ellipse2D.Float(14 + i * 11, 41, 5, 5));
        }
        // faixa de proteção (indica "patrulha")
        g.setColor(new Color(0xE8683F));
        g.fill(new RoundRectangle2D.Float(22, 47, 20, 4, 3, 3));
        g.translate(-x0, 0);
    }
}
