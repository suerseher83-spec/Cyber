package com.cybershell;

import java.util.Calendar;
import java.util.Enumeration;
import java.util.Vector;
import javax.microedition.lcdui.Canvas;
import javax.microedition.lcdui.Command;
import javax.microedition.lcdui.CommandListener;
import javax.microedition.lcdui.Display;
import javax.microedition.lcdui.Displayable;
import javax.microedition.lcdui.Font;
import javax.microedition.lcdui.Graphics;
import javax.microedition.lcdui.TextBox;
import javax.microedition.lcdui.TextField;
import javax.microedition.media.Manager;
import javax.microedition.midlet.MIDlet;
import javax.microedition.midlet.MIDletStateChangeException;
import javax.microedition.pim.Contact;
import javax.microedition.pim.ContactList;
import javax.microedition.pim.PIM;
import javax.microedition.rms.RecordEnumeration;
import javax.microedition.rms.RecordStore;

public class CyberShellMIDlet extends MIDlet {
    private Display display;
    private ShellCanvas shellCanvas;

    public CyberShellMIDlet() {}

    protected void startApp() throws MIDletStateChangeException {
        if (display == null) {
            display = Display.getDisplay(this);
            shellCanvas = new ShellCanvas(this);
        }
        display.setCurrent(shellCanvas);
    }

    protected void pauseApp() {}

    protected void destroyApp(boolean unconditional) throws MIDletStateChangeException {
        if (shellCanvas != null) shellCanvas.stop();
    }

    public void showScreen(Displayable d) {
        if (display != null && d != null) display.setCurrent(d);
    }

    public void showHome() {
        if (shellCanvas != null) {
            shellCanvas.resume();
            display.setCurrent(shellCanvas);
        }
    }

    public void dialNumber(String number) {
        if (number == null || number.length() == 0) return;
        try {
            platformRequest("tel:" + number);
        } catch (Exception e) {
            playErrorTone();
        }
    }

    public void vibrate(int ms) {
        if (display != null) {
            try { display.vibrate(ms); } catch (Exception ignored) {}
        }
    }

    public void flashBacklight(int ms) {
        if (display != null) {
            try { display.flashBacklight(ms); } catch (Exception ignored) {}
        }
    }

    public void playClick() {
        if (!Theme.soundEnabled) return;
        try { Manager.playTone(76, 18, 35); } catch (Exception ignored) {}
    }

    public void playConfirm() {
        if (!Theme.soundEnabled) return;
        try { Manager.playTone(84, 35, 45); } catch (Exception ignored) {}
    }

    public void playErrorTone() {
        if (!Theme.soundEnabled) return;
        try { Manager.playTone(48, 90, 60); } catch (Exception ignored) {}
    }

    public void exitApp() {
        try { destroyApp(true); } catch (MIDletStateChangeException ignored) {}
        notifyDestroyed();
    }
}

class Theme {
    public static final int MATRIX_GREEN = 0;
    public static final int AMBER_CRT = 1;
    public static final int CYBER_CYAN = 2;

    public static int currentTheme = MATRIX_GREEN;
    public static boolean soundEnabled = true;

    public static final Font FONT_SMALL = Font.getFont(Font.FACE_MONOSPACE, Font.STYLE_PLAIN, Font.SIZE_SMALL);
    public static final Font FONT_BOLD = Font.getFont(Font.FACE_MONOSPACE, Font.STYLE_BOLD, Font.SIZE_SMALL);
    public static final Font FONT_LARGE = Font.getFont(Font.FACE_MONOSPACE, Font.STYLE_BOLD, Font.SIZE_LARGE);

    public static int bg() { return 0x05080A; }
    public static int panelBg() { return 0x0D1418; }
    public static int alertColor() { return 0xFF3355; }
    public static int textWhite() { return 0xE6FFF2; }

    public static int primary() {
        if (currentTheme == AMBER_CRT) return 0xFFB000;
        if (currentTheme == CYBER_CYAN) return 0x00E5FF;
        return 0x00FF66;
    }

    public static int dim() {
        if (currentTheme == AMBER_CRT) return 0x7A5400;
        if (currentTheme == CYBER_CYAN) return 0x006A78;
        return 0x007A33;
    }

    public static String themeName() {
        if (currentTheme == AMBER_CRT) return "AMBER";
        if (currentTheme == CYBER_CYAN) return "CYAN";
        return "MATRIX";
    }

    public static void cycleTheme() { currentTheme = (currentTheme + 1) % 3; }

    public static void drawScanlines(Graphics g, int w, int h) {
        g.setColor(0x091014);
        for (int y = 0; y < h; y += 4) g.drawLine(0, y, w, y);
    }

    public static void drawHeader(Graphics g, int w, String title, String rightText) {
        g.setColor(panelBg());
        g.fillRect(0, 0, w, 24);
        g.setColor(primary());
        g.drawLine(0, 24, w, 24);
        g.setFont(FONT_BOLD);
        g.drawString(title, 6, 4, Graphics.TOP | Graphics.LEFT);
        if (rightText != null) {
            g.setColor(dim());
            g.drawString(rightText, w - 6, 4, Graphics.TOP | Graphics.RIGHT);
        }
    }

    public static void drawFooter(Graphics g, int w, int h, String leftLabel, String rightLabel) {
        int barH = 20;
        g.setColor(panelBg());
        g.fillRect(0, h - barH, w, barH);
        g.setColor(dim());
        g.drawLine(0, h - barH, w, h - barH);
        g.setFont(FONT_SMALL);
        g.setColor(primary());
        if (leftLabel != null) g.drawString(leftLabel, 6, h - barH + 3, Graphics.TOP | Graphics.LEFT);
        if (rightLabel != null) g.drawString(rightLabel, w - 6, h - barH + 3, Graphics.TOP | Graphics.RIGHT);
    }
}

class ShellCanvas extends Canvas implements Runnable {
    private final CyberShellMIDlet midlet;
    private volatile boolean running = true;
    private volatile boolean active = true;
    private int selectedIndex = 0;
    private int tick = 0;

    private final String[] menuItems = {
        "[1] DIALER / REHBER",
        "[2] GIZLI KASA",
        "[3] POMODORO",
        "[4] STROB / FENER",
        "[5] SISTEM BILGISI"
    };
    private final String[] menuDesc = {
        "JSR-75 rehber ara + hizli arama",
        "PIN korumali sifreli notlar",
        "25/5 dk terminal odak sayaci",
        "Ekran feneri, strob ve SOS",
        "RAM, JVM ve donanim raporu"
    };

    public ShellCanvas(CyberShellMIDlet midlet) {
        this.midlet = midlet;
        setFullScreenMode(true);
        new Thread(this).start();
    }

    public void resume() { active = true; repaint(); }
    public void stop() { active = false; running = false; }

    public void run() {
        while (running) {
            try { Thread.sleep(500); } catch (InterruptedException ignored) {}
            if (active && isShown()) { tick++; repaint(); }
        }
    }

    private String pad2(int n) { return (n < 10 ? "0" : "") + n; }

    private String getTimeStr() {
        Calendar c = Calendar.getInstance();
        return pad2(c.get(Calendar.HOUR_OF_DAY)) + ":" + pad2(c.get(Calendar.MINUTE)) + ":" + pad2(c.get(Calendar.SECOND));
    }

    protected void paint(Graphics g) {
        int w = getWidth(), h = getHeight();
        g.setColor(Theme.bg());
        g.fillRect(0, 0, w, h);
        Theme.drawScanlines(g, w, h);
        Theme.drawHeader(g, w, "CYBERSHELL v1.0", getTimeStr());

        int y = 32;
        g.setFont(Theme.FONT_SMALL);
        g.setColor(Theme.dim());
        long freeKb = Runtime.getRuntime().freeMemory() / 1024L;
        g.drawString("root@nokia6303:~# free=" + freeKb + "KB", 8, y, Graphics.TOP | Graphics.LEFT);
        y += 16;

        g.setColor(Theme.primary());
        g.drawString("> SELECT_MODULE" + ((tick % 2 == 0) ? "_" : " "), 8, y, Graphics.TOP | Graphics.LEFT);
        y += 20;

        int itemH = 34;
        for (int i = 0; i < menuItems.length; i++) {
            boolean sel = (i == selectedIndex);
            if (sel) {
                g.setColor(Theme.panelBg());
                g.fillRect(6, y, w - 12, itemH - 3);
                g.setColor(Theme.primary());
                g.drawRect(6, y, w - 12, itemH - 3);
                g.fillRect(6, y, 4, itemH - 3);
            } else {
                g.setColor(Theme.dim());
                g.drawRect(6, y, w - 12, itemH - 3);
            }
            g.setFont(Theme.FONT_BOLD);
            g.setColor(sel ? Theme.textWhite() : Theme.primary());
            g.drawString(menuItems[i], 14, y + 3, Graphics.TOP | Graphics.LEFT);
            g.setFont(Theme.FONT_SMALL);
            g.setColor(sel ? Theme.primary() : Theme.dim());
            g.drawString(menuDesc[i], 14, y + 17, Graphics.TOP | Graphics.LEFT);
            y += itemH;
        }

        g.setFont(Theme.FONT_SMALL);
        g.setColor(Theme.dim());
        g.drawString("[*]Tema:" + Theme.themeName() + "  [#]Ses:" + (Theme.soundEnabled ? "ON" : "OFF"), 8, h - 38, Graphics.TOP | Graphics.LEFT);
        Theme.drawFooter(g, w, h, "AC [OK]", "CIKIS [0]");
    }

    protected void keyPressed(int keyCode) {
        midlet.playClick();
        if (keyCode == KEY_NUM1) { openModule(0); return; }
        if (keyCode == KEY_NUM2) { openModule(1); return; }
        if (keyCode == KEY_NUM3) { openModule(2); return; }
        if (keyCode == KEY_NUM4) { openModule(3); return; }
        if (keyCode == KEY_NUM5) { openModule(4); return; }
        if (keyCode == KEY_STAR) { Theme.cycleTheme(); repaint(); return; }
        if (keyCode == KEY_POUND) { Theme.soundEnabled = !Theme.soundEnabled; repaint(); return; }
        if (keyCode == KEY_NUM0 || keyCode == -7) { midlet.exitApp(); return; }
        if (keyCode == -6) { openModule(selectedIndex); return; }

        int game = getGameAction(keyCode);
        if (game == UP) {
            selectedIndex = (selectedIndex - 1 + menuItems.length) % menuItems.length;
            repaint();
        } else if (game == DOWN) {
            selectedIndex = (selectedIndex + 1) % menuItems.length;
            repaint();
        } else if (game == FIRE) {
            openModule(selectedIndex);
        }
    }

    private void openModule(int idx) {
        active = false;
        midlet.playConfirm();
        if (idx == 0) midlet.showScreen(new ContactsCanvas(midlet));
        else if (idx == 1) midlet.showScreen(new VaultCanvas(midlet));
        else if (idx == 2) midlet.showScreen(new PomodoroCanvas(midlet));
        else if (idx == 3) midlet.showScreen(new FlashCanvas(midlet));
        else if (idx == 4) midlet.showScreen(new SysInfoCanvas(midlet));
    }
}

class ContactsCanvas extends Canvas implements Runnable, CommandListener {
    private final CyberShellMIDlet midlet;
    private final Vector allNames = new Vector();
    private final Vector allPhones = new Vector();
    private final Vector filtIdx = new Vector();
    private String statusMsg = "REHBER YUKLENIYOR...";
    private String filter = "";
    private int selected = 0, scrollOffset = 0;
    private boolean loading = true;
    private TextBox inputBox;
    private int inputMode = 0;
    private final Command cmdOk = new Command("TAMAM", Command.OK, 1);
    private final Command cmdCancel = new Command("IPTAL", Command.CANCEL, 2);

    public ContactsCanvas(CyberShellMIDlet midlet) {
        this.midlet = midlet;
        setFullScreenMode(true);
        new Thread(this).start();
    }

    public void run() {
        ContactList list = null;
        try {
            PIM pim = PIM.getInstance();
            if (pim == null) { statusMsg = "PIM API DESTEKLENMIYOR"; loading = false; repaint(); return; }
            list = (ContactList) pim.openPIMList(PIM.CONTACT_LIST, PIM.READ_ONLY);
            Enumeration en = list.items();
            while (en.hasMoreElements()) {
                Contact c = (Contact) en.nextElement();
                String name = extractName(c);
                String phone = extractPhone(c);
                if (phone != null && phone.length() > 0) {
                    allNames.addElement(name);
                    allPhones.addElement(phone);
                }
            }
            statusMsg = allNames.size() + " KISI HAZIR";
        } catch (SecurityException se) {
            statusMsg = "REHBER IZNI REDDEDILDI";
        } catch (Throwable t) {
            statusMsg = "PIM HATA: " + t.getMessage();
        } finally {
            if (list != null) try { list.close(); } catch (Exception ignored) {}
            loading = false;
            applyFilter();
            repaint();
        }
    }

    private String extractName(Contact c) {
        try {
            if (c.countValues(Contact.FORMATTED_NAME) > 0) {
                String s = c.getString(Contact.FORMATTED_NAME, 0);
                if (s != null && s.trim().length() > 0) return s.trim();
            }
        } catch (Exception ignored) {}
        try {
            if (c.countValues(Contact.NAME) > 0) {
                String[] arr = c.getStringArray(Contact.NAME, 0);
                if (arr != null) {
                    String g = (arr.length > Contact.NAME_GIVEN && arr[Contact.NAME_GIVEN] != null) ? arr[Contact.NAME_GIVEN] : "";
                    String f = (arr.length > Contact.NAME_FAMILY && arr[Contact.NAME_FAMILY] != null) ? arr[Contact.NAME_FAMILY] : "";
                    String full = (g + " " + f).trim();
                    if (full.length() > 0) return full;
                }
            }
        } catch (Exception ignored) {}
        return "ISIMSIZ";
    }

    private String extractPhone(Contact c) {
        try { if (c.countValues(Contact.TEL) > 0) return c.getString(Contact.TEL, 0); } catch (Exception ignored) {}
        return "";
    }

    private void applyFilter() {
        filtIdx.removeAllElements();
        String q = filter.toLowerCase();
        for (int i = 0; i < allNames.size(); i++) {
            String n = ((String) allNames.elementAt(i)).toLowerCase();
            String p = (String) allPhones.elementAt(i);
            if (q.length() == 0 || n.indexOf(q) >= 0 || p.indexOf(q) >= 0) filtIdx.addElement(new Integer(i));
        }
        selected = 0; scrollOffset = 0;
    }

    protected void paint(Graphics g) {
        int w = getWidth(), h = getHeight();
        g.setColor(Theme.bg()); g.fillRect(0, 0, w, h);
        Theme.drawScanlines(g, w, h);
        Theme.drawHeader(g, w, "DIALER / REHBER", filtIdx.size() + " KAYIT");

        int y = 30;
        g.setFont(Theme.FONT_SMALL); g.setColor(Theme.dim());
        g.drawString(filter.length() == 0 ? "[*]Ara  [#]Manuel Ara" : "FILTRE: " + filter + " ([*]Sil)", 8, y, Graphics.TOP | Graphics.LEFT);
        y += 16;

        if (loading || filtIdx.size() == 0) {
            g.setColor(Theme.primary()); g.drawString("> " + statusMsg, 8, y + 12, Graphics.TOP | Graphics.LEFT);
            g.setColor(Theme.dim()); g.drawString("[#] ile numara cevirebilirsin", 8, y + 30, Graphics.TOP | Graphics.LEFT);
        } else {
            int maxRows = Math.max(1, (h - 74) / 30);
            if (selected < scrollOffset) scrollOffset = selected;
            if (selected >= scrollOffset + maxRows) scrollOffset = selected - maxRows + 1;
            for (int r = 0; r < maxRows && (scrollOffset + r) < filtIdx.size(); r++) {
                int listPos = scrollOffset + r;
                int realIdx = ((Integer) filtIdx.elementAt(listPos)).intValue();
                boolean sel = (listPos == selected);
                if (sel) {
                    g.setColor(Theme.panelBg()); g.fillRect(6, y, w - 12, 27);
                    g.setColor(Theme.primary()); g.drawRect(6, y, w - 12, 27);
                }
                g.setFont(Theme.FONT_BOLD); g.setColor(sel ? Theme.textWhite() : Theme.primary());
                g.drawString((String) allNames.elementAt(realIdx), 10, y + 2, Graphics.TOP | Graphics.LEFT);
                g.setFont(Theme.FONT_SMALL); g.setColor(Theme.dim());
                g.drawString((String) allPhones.elementAt(realIdx), 10, y + 14, Graphics.TOP | Graphics.LEFT);
                y += 30;
            }
        }
        Theme.drawFooter(g, w, h, "ARA [OK]", "GERI [0]");
    }

    protected void keyPressed(int keyCode) {
        midlet.playClick();
        if (keyCode == KEY_NUM0 || keyCode == -7) { midlet.showHome(); return; }
        if (keyCode == KEY_STAR) {
            if (filter.length() > 0) { filter = ""; applyFilter(); repaint(); }
            else {
                inputMode = 1;
                inputBox = new TextBox("Rehberde Ara", filter, 24, TextField.ANY);
                inputBox.addCommand(cmdOk); inputBox.addCommand(cmdCancel); inputBox.setCommandListener(this);
                midlet.showScreen(inputBox);
            }
            return;
        }
        if (keyCode == KEY_POUND) {
            inputMode = 2;
            inputBox = new TextBox("Numara Cevir", "", 20, TextField.PHONENUMBER);
            inputBox.addCommand(cmdOk); inputBox.addCommand(cmdCancel); inputBox.setCommandListener(this);
            midlet.showScreen(inputBox);
            return;
        }
        int game = getGameAction(keyCode);
        if (game == UP && filtIdx.size() > 0) { selected = (selected - 1 + filtIdx.size()) % filtIdx.size(); repaint(); }
        else if (game == DOWN && filtIdx.size() > 0) { selected = (selected + 1) % filtIdx.size(); repaint(); }
        else if ((game == FIRE || keyCode == -6) && filtIdx.size() > 0) {
            int realIdx = ((Integer) filtIdx.elementAt(selected)).intValue();
            midlet.playConfirm();
            midlet.dialNumber((String) allPhones.elementAt(realIdx));
        }
    }

    public void commandAction(Command c, Displayable d) {
        if (c == cmdOk && inputBox != null) {
            String val = inputBox.getString().trim();
            if (inputMode == 1) { filter = val; applyFilter(); }
            else if (inputMode == 2 && val.length() > 0) midlet.dialNumber(val);
        }
        midlet.showScreen(this);
    }
}

class VaultCanvas extends Canvas implements CommandListener {
    private static final String RS_NAME = "cs_vault_v1";
    private static final String DEFAULT_PIN = "1337";
    private final CyberShellMIDlet midlet;
    private boolean unlocked = false, viewingNote = false;
    private String pinEntry = "", storedPin = DEFAULT_PIN, pinError = "";
    private final Vector noteIds = new Vector();
    private final Vector noteTexts = new Vector();
    private int selected = 0;
    private TextBox editor;
    private final Command cmdSave = new Command("KAYDET", Command.OK, 1);
    private final Command cmdCancel = new Command("IPTAL", Command.CANCEL, 2);

    public VaultCanvas(CyberShellMIDlet midlet) {
        this.midlet = midlet;
        setFullScreenMode(true);
        loadPinAndNotes();
    }

    private byte[] xorCrypt(byte[] data, String key) {
        byte[] k = key.getBytes(), out = new byte[data.length];
        for (int i = 0; i < data.length; i++) out[i] = (byte) (data[i] ^ k[i % k.length] ^ (i & 0xFF));
        return out;
    }

    private void loadPinAndNotes() {
        noteIds.removeAllElements(); noteTexts.removeAllElements();
        RecordStore rs = null;
        try {
            rs = RecordStore.openRecordStore(RS_NAME, true);
            if (rs.getNumRecords() == 0) {
                byte[] p = ("PIN:" + DEFAULT_PIN).getBytes();
                rs.addRecord(p, 0, p.length);
            }
            RecordEnumeration re = rs.enumerateRecords(null, null, false);
            while (re.hasNextElement()) {
                int id = re.nextRecordId();
                byte[] raw = rs.getRecord(id);
                String plain = new String(raw);
                if (plain.startsWith("PIN:")) storedPin = plain.substring(4);
                else {
                    noteIds.addElement(new Integer(id));
                    noteTexts.addElement(new String(xorCrypt(raw, storedPin)));
                }
            }
            re.destroy();
        } catch (Exception ignored) {
        } finally {
            if (rs != null) try { rs.closeRecordStore(); } catch (Exception ignored) {}
        }
    }

    private void addEncryptedNote(String text) {
        RecordStore rs = null;
        try {
            rs = RecordStore.openRecordStore(RS_NAME, true);
            byte[] enc = xorCrypt(text.getBytes(), storedPin);
            rs.addRecord(enc, 0, enc.length);
        } catch (Exception ignored) {
        } finally {
            if (rs != null) try { rs.closeRecordStore(); } catch (Exception ignored) {}
        }
        loadPinAndNotes();
    }

    private void deleteSelectedNote() {
        if (noteIds.size() == 0) return;
        int recId = ((Integer) noteIds.elementAt(selected)).intValue();
        RecordStore rs = null;
        try {
            rs = RecordStore.openRecordStore(RS_NAME, true);
            rs.deleteRecord(recId);
        } catch (Exception ignored) {
        } finally {
            if (rs != null) try { rs.closeRecordStore(); } catch (Exception ignored) {}
        }
        loadPinAndNotes();
        if (selected >= noteTexts.size() && selected > 0) selected--;
    }

    protected void paint(Graphics g) {
        int w = getWidth(), h = getHeight();
        g.setColor(Theme.bg()); g.fillRect(0, 0, w, h);
        Theme.drawScanlines(g, w, h);

        if (!unlocked) {
            Theme.drawHeader(g, w, "GIZLI KASA", "KILITLI");
            g.setFont(Theme.FONT_BOLD); g.setColor(Theme.primary());
            g.drawString("ERISIM PIN KODUNU GIRIN:", 14, 60, Graphics.TOP | Graphics.LEFT);
            g.setColor(Theme.panelBg()); g.fillRect(24, 88, w - 48, 34);
            g.setColor(Theme.primary()); g.drawRect(24, 88, w - 48, 34);
            String stars = "";
            for (int i = 0; i < pinEntry.length(); i++) stars += "* ";
            g.setFont(Theme.FONT_LARGE); g.setColor(Theme.textWhite());
            g.drawString(stars.length() == 0 ? "_ _ _ _" : stars, w / 2, 95, Graphics.TOP | Graphics.HCENTER);
            g.setFont(Theme.FONT_SMALL); g.setColor(Theme.dim());
            g.drawString("Varsayilan PIN: 1337", 14, 136, Graphics.TOP | Graphics.LEFT);
            if (pinError.length() > 0) { g.setColor(Theme.alertColor()); g.drawString(pinError, 14, 156, Graphics.TOP | Graphics.LEFT); }
            Theme.drawFooter(g, w, h, "SIL [*]", "GERI [#]");
            return;
        }
        if (viewingNote && noteTexts.size() > 0) {
            Theme.drawHeader(g, w, "NOT #" + (selected + 1), "SIFRELI");
            drawWrapped(g, (String) noteTexts.elementAt(selected), 10, 34, w - 20, h - 64);
            Theme.drawFooter(g, w, h, "SIL [*]", "LISTE [0]");
            return;
        }
        Theme.drawHeader(g, w, "GIZLI KASA", noteTexts.size() + " NOT");
        int y = 32;
        if (noteTexts.size() == 0) {
            g.setFont(Theme.FONT_SMALL); g.setColor(Theme.dim());
            g.drawString("> Kasa bos.", 10, y + 10, Graphics.TOP | Graphics.LEFT);
            g.setColor(Theme.primary()); g.drawString("[*] Yeni sifreli not ekle", 10, y + 28, Graphics.TOP | Graphics.LEFT);
        } else {
            int maxRows = (h - 74) / 26;
            for (int i = 0; i < noteTexts.size() && i < maxRows; i++) {
                boolean sel = (i == selected);
                if (sel) {
                    g.setColor(Theme.panelBg()); g.fillRect(6, y, w - 12, 23);
                    g.setColor(Theme.primary()); g.drawRect(6, y, w - 12, 23);
                }
                String txt = (String) noteTexts.elementAt(i);
                if (txt.length() > 26) txt = txt.substring(0, 23) + "...";
                g.setFont(Theme.FONT_SMALL); g.setColor(sel ? Theme.textWhite() : Theme.primary());
                g.drawString("> " + txt, 12, y + 4, Graphics.TOP | Graphics.LEFT);
                y += 26;
            }
        }
        Theme.drawFooter(g, w, h, "EKLE [*]  OKU [OK]", "GERI [0]");
    }

    private void drawWrapped(Graphics g, String text, int x, int y, int maxW, int maxH) {
        g.setFont(Theme.FONT_SMALL); g.setColor(Theme.textWhite());
        int lineH = 15, curY = y, idx = 0;
        while (idx < text.length() && curY + lineH < y + maxH) {
            int end = idx;
            while (end < text.length() && Theme.FONT_SMALL.stringWidth(text.substring(idx, end + 1)) <= maxW) {
                if (text.charAt(end) == '\n') { end++; break; }
                end++;
            }
            if (end == idx) end++;
            g.drawString(text.substring(idx, end).trim(), x, curY, Graphics.TOP | Graphics.LEFT);
            curY += lineH; idx = end;
        }
    }

    protected void keyPressed(int keyCode) {
        midlet.playClick();
        if (!unlocked) {
            if (keyCode == KEY_POUND || keyCode == -7) { midlet.showHome(); return; }
            if (keyCode == KEY_STAR) { if (pinEntry.length() > 0) pinEntry = pinEntry.substring(0, pinEntry.length() - 1); repaint(); return; }
            if (keyCode >= KEY_NUM0 && keyCode <= KEY_NUM9 && pinEntry.length() < 4) {
                pinEntry += String.valueOf(keyCode - KEY_NUM0); pinError = "";
                if (pinEntry.length() == 4) {
                    if (pinEntry.equals(storedPin)) { unlocked = true; midlet.playConfirm(); }
                    else { pinError = "HATALI PIN!"; pinEntry = ""; midlet.playErrorTone(); midlet.vibrate(180); }
                }
                repaint();
            }
            return;
        }
        if (viewingNote) {
            if (keyCode == KEY_NUM0 || keyCode == -7) { viewingNote = false; repaint(); }
            else if (keyCode == KEY_STAR) { deleteSelectedNote(); viewingNote = false; repaint(); }
            return;
        }
        if (keyCode == KEY_NUM0 || keyCode == -7) { midlet.showHome(); return; }
        if (keyCode == KEY_STAR) {
            editor = new TextBox("Yeni Sifreli Not", "", 200, TextField.ANY);
            editor.addCommand(cmdSave); editor.addCommand(cmdCancel); editor.setCommandListener(this);
            midlet.showScreen(editor); return;
        }
        if (keyCode == KEY_POUND) { deleteSelectedNote(); repaint(); return; }
        int game = getGameAction(keyCode);
        if (game == UP && noteTexts.size() > 0) { selected = (selected - 1 + noteTexts.size()) % noteTexts.size(); repaint(); }
        else if (game == DOWN && noteTexts.size() > 0) { selected = (selected + 1) % noteTexts.size(); repaint(); }
        else if ((game == FIRE || keyCode == -6) && noteTexts.size() > 0) { viewingNote = true; repaint(); }
    }

    public void commandAction(Command c, Displayable d) {
        if (c == cmdSave && editor != null) {
            String txt = editor.getString().trim();
            if (txt.length() > 0) { addEncryptedNote(txt); midlet.playConfirm(); }
        }
        midlet.showScreen(this);
    }
}

class PomodoroCanvas extends Canvas implements Runnable {
    private static final int WORK_SEC = 25 * 60, BREAK_SEC = 5 * 60;
    private final CyberShellMIDlet midlet;
    private volatile boolean running = true, ticking = false;
    private boolean isBreak = false;
    private int remaining = WORK_SEC, sessionsDone = 0;

    public PomodoroCanvas(CyberShellMIDlet midlet) {
        this.midlet = midlet;
        setFullScreenMode(true);
        new Thread(this).start();
    }

    public void run() {
        while (running) {
            try { Thread.sleep(1000); } catch (InterruptedException ignored) {}
            if (ticking && isShown()) {
                if (remaining > 0) remaining--;
                else {
                    ticking = false; midlet.vibrate(400); midlet.flashBacklight(400); midlet.playConfirm();
                    if (!isBreak) { sessionsDone++; isBreak = true; remaining = BREAK_SEC; }
                    else { isBreak = false; remaining = WORK_SEC; }
                }
                repaint();
            }
        }
    }

    protected void paint(Graphics g) {
        int w = getWidth(), h = getHeight();
        g.setColor(Theme.bg()); g.fillRect(0, 0, w, h);
        Theme.drawScanlines(g, w, h);
        Theme.drawHeader(g, w, "POMODORO", "TUR: " + sessionsDone);
        g.setFont(Theme.FONT_BOLD); g.setColor(isBreak ? Theme.textWhite() : Theme.primary());
        g.drawString(isBreak ? "[ MOLA MODU ]" : "[ ODAK MODU ]", w / 2, 54, Graphics.TOP | Graphics.HCENTER);

        int min = remaining / 60, sec = remaining % 60;
        g.setFont(Theme.FONT_LARGE); g.setColor(Theme.textWhite());
        g.drawString((min < 10 ? "0" : "") + min + ":" + (sec < 10 ? "0" : "") + sec, w / 2, 86, Graphics.TOP | Graphics.HCENTER);

        int total = isBreak ? BREAK_SEC : WORK_SEC;
        int barW = w - 40, fillW = ((total - remaining) * barW) / total;
        g.setColor(Theme.panelBg()); g.fillRect(20, 130, barW, 18);
        g.setColor(Theme.primary()); g.fillRect(20, 130, fillW, 18); g.drawRect(20, 130, barW, 18);

        g.setFont(Theme.FONT_SMALL); g.setColor(Theme.dim());
        g.drawString(ticking ? "DURUM: CALISIYOR" : "DURUM: DURAKLATILDI", w / 2, 162, Graphics.TOP | Graphics.HCENTER);
        g.drawString("[OK] Baslat/Dur  [*] Sifirla", w / 2, 194, Graphics.TOP | Graphics.HCENTER);
        g.drawString("[#] Mod Degistir", w / 2, 212, Graphics.TOP | Graphics.HCENTER);
        Theme.drawFooter(g, w, h, ticking ? "DURAKLAT [OK]" : "BASLAT [OK]", "GERI [0]");
    }

    protected void keyPressed(int keyCode) {
        midlet.playClick();
        if (keyCode == KEY_NUM0 || keyCode == -7) { running = false; midlet.showHome(); return; }
        int game = getGameAction(keyCode);
        if (game == FIRE || keyCode == KEY_NUM5 || keyCode == -6) { ticking = !ticking; repaint(); }
        else if (keyCode == KEY_STAR) { ticking = false; remaining = isBreak ? BREAK_SEC : WORK_SEC; repaint(); }
        else if (keyCode == KEY_POUND) { ticking = false; isBreak = !isBreak; remaining = isBreak ? BREAK_SEC : WORK_SEC; repaint(); }
    }
}

class FlashCanvas extends Canvas implements Runnable {
    private final CyberShellMIDlet midlet;
    private volatile boolean running = true;
    private int mode = 0, strobeDelayMs = 120, sosStep = 0;
    private boolean lightOn = true;
    private final int[] sosPattern = { 180,180,180,180,180,420, 450,180,450,180,450,420, 180,180,180,180,180,900 };

    public FlashCanvas(CyberShellMIDlet midlet) {
        this.midlet = midlet;
        setFullScreenMode(true);
        new Thread(this).start();
    }

    public void run() {
        while (running) {
            try {
                if (mode == 0) { lightOn = true; midlet.flashBacklight(200); Thread.sleep(250); }
                else if (mode == 1) { lightOn = !lightOn; if (lightOn) midlet.flashBacklight(strobeDelayMs); repaint(); Thread.sleep(strobeDelayMs); }
                else { lightOn = (sosStep % 2 == 0); int d = sosPattern[sosStep]; if (lightOn) midlet.flashBacklight(d); repaint(); sosStep = (sosStep + 1) % sosPattern.length; Thread.sleep(d); }
            } catch (InterruptedException ignored) {}
        }
    }

    protected void paint(Graphics g) {
        int w = getWidth(), h = getHeight();
        g.setColor(lightOn ? 0xFFFFFF : 0x05080A); g.fillRect(0, 0, w, h);
        g.setColor(lightOn ? 0x000000 : Theme.primary()); g.setFont(Theme.FONT_BOLD);
        g.drawString((mode == 0) ? "SABIT FENER" : (mode == 1 ? "STROB (" + strobeDelayMs + "ms)" : "SOS MORSE"), w / 2, 16, Graphics.TOP | Graphics.HCENTER);
        g.setFont(Theme.FONT_SMALL);
        g.drawString("[1]Fener  [2]Strob  [3]SOS", w / 2, h - 54, Graphics.TOP | Graphics.HCENTER);
        g.drawString("[Yukari/Asagi] Hiz   [0] Geri", w / 2, h - 36, Graphics.TOP | Graphics.HCENTER);
    }

    protected void keyPressed(int keyCode) {
        if (keyCode == KEY_NUM0 || keyCode == -7) { running = false; midlet.showHome(); return; }
        if (keyCode == KEY_NUM1) { mode = 0; lightOn = true; repaint(); }
        else if (keyCode == KEY_NUM2) { mode = 1; repaint(); }
        else if (keyCode == KEY_NUM3) { mode = 2; sosStep = 0; repaint(); }
        else {
            int game = getGameAction(keyCode);
            if (game == UP && strobeDelayMs > 50) { strobeDelayMs -= 20; repaint(); }
            else if (game == DOWN && strobeDelayMs < 500) { strobeDelayMs += 20; repaint(); }
        }
    }
}

class SysInfoCanvas extends Canvas {
    private final CyberShellMIDlet midlet;
    public SysInfoCanvas(CyberShellMIDlet midlet) { this.midlet = midlet; setFullScreenMode(true); }
    private String prop(String k) { String v = System.getProperty(k); return (v == null) ? "N/A" : v; }

    protected void paint(Graphics g) {
        int w = getWidth(), h = getHeight();
        g.setColor(Theme.bg()); g.fillRect(0, 0, w, h);
        Theme.drawScanlines(g, w, h);
        Theme.drawHeader(g, w, "SISTEM BILGISI", "6303");
        Runtime rt = Runtime.getRuntime();
        int y = 34, s = 20;
        g.setFont(Theme.FONT_SMALL);
        drawRow(g, "PLATFORM:", prop("microedition.platform"), y); y += s;
        drawRow(g, "PROFILE:", prop("microedition.profiles"), y); y += s;
        drawRow(g, "CONFIG:", prop("microedition.configuration"), y); y += s;
        drawRow(g, "LOCALE:", prop("microedition.locale"), y); y += s;
        drawRow(g, "EKRAN:", w + "x" + h, y); y += s;
        drawRow(g, "BOS RAM:", (rt.freeMemory() / 1024L) + " KB", y); y += s;
        drawRow(g, "TOPLAM RAM:", (rt.totalMemory() / 1024L) + " KB", y); y += s;
        drawRow(g, "PIM (JSR-75):", prop("microedition.pim.version"), y);
        Theme.drawFooter(g, w, h, "GC CALISTIR [*]", "GERI [0]");
    }

    private void drawRow(Graphics g, String l, String v, int y) {
        g.setColor(Theme.dim()); g.drawString(l, 8, y, Graphics.TOP | Graphics.LEFT);
        g.setColor(Theme.textWhite()); g.drawString(v, 108, y, Graphics.TOP | Graphics.LEFT);
    }

    protected void keyPressed(int keyCode) {
        midlet.playClick();
        if (keyCode == KEY_NUM0 || keyCode == -7) midlet.showHome();
        else if (keyCode == KEY_STAR) { System.gc(); midlet.playConfirm(); repaint(); }
    }
}
