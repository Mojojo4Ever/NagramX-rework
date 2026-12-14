package ws.vinta.pangu;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertTrue;

import org.junit.Test;

public class PanguTest {

    /** Nagram's Pangu inserts a THIN SPACE (U+2009), not a regular space. */
    private static final String S = " ";

    private final Pangu pangu = new Pangu();

    @Test
    public void addsSpaceBetweenCjkAndLatin() {
        assertEquals("当你凝视着" + S + "bug，bug" + S + "也凝视着你", pangu.spacingText("当你凝视着bug，bug也凝视着你"));
    }

    @Test
    public void addsSpaceBetweenCjkAndDigits() {
        assertEquals("共" + S + "3" + S + "个", pangu.spacingText("共3个"));
    }

    @Test
    public void leavesLatinOnlyTextAlone() {
        String text = "Hello, world! 123 (test) #tag";
        assertEquals(text, pangu.spacingText(text));
    }

    @Test
    public void keepsUrlsIntact() {
        String url = "https://example.com/path?q=1";
        assertTrue(pangu.spacingText("请看" + url).contains(url));
    }

    @Test
    public void isIdempotent() {
        String[] samples = {"当你凝视着bug，bug也凝视着你", "共3个apple和5个梨", "請看https://example.com很棒", "#标签abc"};
        for (String s : samples) {
            String once = pangu.spacingText(s);
            assertEquals(s, once, pangu.spacingText(once));
        }
    }
}
