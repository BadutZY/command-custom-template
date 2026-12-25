package com.example.command.screen;

import com.example.command.config.CommandConfig;
import com.example.command.MinecraftCommands;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.*;
import java.util.stream.Collectors;

public class CommandCustomScreen extends Screen {

    private final Screen parent;

    // ── Tabs ──────────────────────────────────────────────────────────────────
    private static final int TAB_EDIT = 0;
    private static final int TAB_LIST = 1;
    private int currentTab = TAB_EDIT;

    // ── Layout anchors ────────────────────────────────────────────────────────
    // Title   : y = 6
    // Tab bar : y = 18..34   (height 16)
    // Divider : y = 35       (1 px line)
    // Content : y = 40...(height-32)
    // Back btn: y = (height-28)
    private static final int TITLE_Y      = 6;
    private static final int TAB_Y        = 18;
    private static final int TAB_H        = 16;
    private static final int CONTENT_Y    = 40;   // top of content area

    // ── Tab 1 – Edit ──────────────────────────────────────────────────────────
    private EditBox originalField;
    private EditBox aliasField;
    private String editingOriginalKey = null;

    // Autocomplete
    private List<String> suggestions  = new ArrayList<>();
    private int  suggestionScroll     = 0;
    private static final int MAX_SUGG = 6;
    private static final int SUGG_H   = 13;

    // ── Tab 2 – List ──────────────────────────────────────────────────────────
    private static class ListRow {
        final String original;
        final String alias;
        int height;    // pixel height of this row
        int yOffset;   // cumulative y from list area top
        ListRow(String o, String a) { original = o; alias = a; }
    }
    private List<ListRow> rows            = new ArrayList<>();
    private int           listScrollPx    = 0;
    private int           totalListH      = 0;

    // List layout constants
    private static final int PAD      = 6;     // inner row padding
    private static final int LINE_H   = 11;    // px per wrapped text line
    private static final int ROW_MINH = 32;    // min row height
    private static final int BTN_W    = 20;    // edit / delete button width
    private static final int BTN_H    = 14;
    private static final int BTN_GAP  = 3;

    // ── Status bar ────────────────────────────────────────────────────────────
    private String statusMsg   = "";
    private int    statusColor = 0xFFFFFFFF;
    private long   statusTime  = 0;

    // ═════════════════════════════════════════════════════════════════════════
    public CommandCustomScreen(Screen parent) {
        super(Component.literal("Command Custom"));
        this.parent = parent;
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  init
    // ═════════════════════════════════════════════════════════════════════════
    @Override
    protected void init() {
        int cx = this.width / 2;
        int tabW = 110;
        int gap  = 4;

        // Two tabs, centred around cx
        addRenderableWidget(Button.builder(Component.literal("§e[Edit Command]"), b -> {
            currentTab = TAB_EDIT;
            editingOriginalKey = null;
            rebuild();
        }).bounds(cx - tabW - gap / 2, TAB_Y, tabW, TAB_H).build());

        addRenderableWidget(Button.builder(Component.literal("§e[Command List]"), b -> {
            currentTab = TAB_LIST;
            rebuild();
        }).bounds(cx + gap / 2, TAB_Y, tabW, TAB_H).build());

        if (currentTab == TAB_EDIT) initEditTab(cx);
        else                         initListTab();

        // Back button
        addRenderableWidget(Button.builder(Component.literal("§cBack"), b -> {
            CommandConfig.save();
            assert minecraft != null;
            minecraft.setScreenAndShow(parent);
        }).bounds(cx - 50, this.height - 26, 100, 20).build());
    }

    // ── Edit tab ──────────────────────────────────────────────────────────────
    private void initEditTab(int cx) {
        int fieldY = CONTENT_Y + 22;  // label at CONTENT_Y+10, field below
        int fieldW = Math.min(155, cx - 18);

        originalField = new EditBox(font,
                cx - fieldW - 6, fieldY, fieldW, 20, Component.literal("Original"));
        originalField.setMaxLength(256);
        originalField.setHint(Component.literal(" "));
        originalField.setResponder(this::onOriginalChanged);
        addRenderableWidget(originalField);

        aliasField = new EditBox(font,
                cx + 6, fieldY, fieldW, 20, Component.literal("Alias"));
        aliasField.setMaxLength(100);
        aliasField.setHint(Component.literal(" "));
        addRenderableWidget(aliasField);

        if (editingOriginalKey != null) {
            String v = CommandConfig.getCommandMappings().get(editingOriginalKey);
            originalField.setValue("/" + editingOriginalKey);
            if (v != null) aliasField.setValue("/" + v);
        }

        String lbl = editingOriginalKey != null ? "§aUpdate Command" : "§aSave Command";
        addRenderableWidget(Button.builder(Component.literal(lbl), b -> doSave())
                .bounds(cx - 52, fieldY + 26, 104, 18).build());

        if (editingOriginalKey != null) {
            addRenderableWidget(Button.builder(Component.literal("§7Cancel Edit"), b -> {
                editingOriginalKey = null;
                rebuild();
            }).bounds(cx - 52, fieldY + 48, 104, 16).build());
        }
    }

    // ── List tab ──────────────────────────────────────────────────────────────
    private void initListTab() {
        refreshRows();
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  List row layout helpers
    // ═════════════════════════════════════════════════════════════════════════

    /** Width of the entire list panel (centred). */
    private int panelW() {
        return Math.min(400, this.width - 24);
    }
    /** Left x of the panel – always perfectly centred. */
    private int panelLeft() {
        return (this.width - panelW()) / 2;
    }
    /** Top y of the list content area (below the column header). */
    private int listTop() {
        // Column header sits at CONTENT_Y+14; list rows start 2px below that
        return CONTENT_Y + 28;
    }
    /** Available height for scrollable rows. */
    private int listAreaH() {
        return this.height - listTop() - 34;
    }
    /** Width available to each text column (symmetric). */
    private int colW() {
        int btnArea = BTN_W * 2 + BTN_GAP * 3;
        // panel = [pad] [leftCol] [divider] [rightCol] [pad] [btnArea] [pad]
        return (panelW() - PAD * 3 - 1 - btnArea) / 2;
    }

    private void refreshRows() {
        rows.clear();
        List<Map.Entry<String, String>> es = new ArrayList<>(CommandConfig.getCommandMappings().entrySet());
        es.sort(Comparator.comparing(Map.Entry::getKey));
        int cw = colW();
        for (Map.Entry<String, String> e : es) {
            ListRow r = new ListRow(e.getKey(), e.getValue());
            int lo = lineCount("/" + e.getKey(),   cw);
            int la = lineCount("/" + e.getValue(), cw);
            r.height = Math.max(ROW_MINH, PAD * 2 + Math.max(lo, la) * LINE_H);
            rows.add(r);
        }
        int y = 0;
        for (ListRow r : rows) { r.yOffset = y; y += r.height + 1; }
        totalListH = y;
        int maxScroll = Math.max(0, totalListH - listAreaH());
        listScrollPx  = Math.min(listScrollPx, maxScroll);
    }

    private int lineCount(String text, int maxW) {
        if (font == null || maxW <= 0) return 1;
        return Math.max(1, (int) Math.ceil((double) font.width(text) / maxW));
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  Suggestion helpers
    // ═════════════════════════════════════════════════════════════════════════
    private void onOriginalChanged(String text) {
        suggestions.clear(); suggestionScroll = 0;
        if (text == null || text.isBlank()) return;
        String q = text.trim();
        if (q.startsWith("/")) q = q.substring(1);
        final String qf = q.toLowerCase();
        suggestions = MinecraftCommands.ALL_COMMANDS.stream()
                .filter(c -> c.toLowerCase().contains(qf))
                .sorted((a, b) -> {
                    boolean as = a.toLowerCase().startsWith(qf), bs = b.toLowerCase().startsWith(qf);
                    return as == bs ? a.compareTo(b) : (as ? -1 : 1);
                }).limit(50).collect(Collectors.toList());
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  Save logic
    // ═════════════════════════════════════════════════════════════════════════
    private void doSave() {
        if (originalField == null || aliasField == null) return;
        String raw0 = originalField.getValue().trim(), rawA = aliasField.getValue().trim();
        if (raw0.isEmpty() || rawA.isEmpty()) { status("§cBoth fields must be filled!", 0xFFFF5555); return; }
        String o = raw0.startsWith("/") ? raw0.substring(1) : raw0;
        String a = rawA.startsWith("/") ? rawA.substring(1) : rawA;
        if (o.isEmpty() || a.isEmpty())     { status("§cInvalid command!", 0xFFFF5555); return; }

        if (editingOriginalKey != null && !editingOriginalKey.equalsIgnoreCase(o))
            CommandConfig.removeMapping(editingOriginalKey);

        Optional<String> conflict = CommandConfig.getOriginalForAlias(a);
        if (conflict.isPresent() && !conflict.get().equalsIgnoreCase(o)) {
            status("§cAlias '/" + a + "' already used by /" + conflict.get() + "!", 0xFFFF5555); return;
        }
        if (CommandConfig.addMapping(o, a)) {
            status("§aSaved! /" + o + " → /" + a, 0xFF55FF55);
            editingOriginalKey = null;
            suggestions.clear();
            // rebuild resets the tab to normal "Save Command" state (removes Update/Cancel buttons)
            rebuild();
        } else {
            status("§cFailed: alias conflict!", 0xFFFF5555);
        }
    }

    private void status(String msg, int color) {
        statusMsg = msg; statusColor = color; statusTime = System.currentTimeMillis();
    }

    // ═════════════════════════════════════════════════════════════════════════
    //  render
    // ═════════════════════════════════════════════════════════════════════════
    @Override
    public void extractRenderState(GuiGraphicsExtractor ctx) {
        // 26.4: mouse position and partial tick are no longer passed as parameters;
        // they are read from the GuiGraphicsExtractor instead.
        int mx = ctx.mouseX();
        int my = ctx.mouseY();

        // 26.1: the background (and blur) is already extracted once per frame by Screen.
        // Extracting the background again here would crash with "Can only blur once per frame".
        super.extractRenderState(ctx);

        int cx = this.width / 2;

        // ── Title ─────────────────────────────────────────────────────────────
        ctx.centeredText(font, "§l§bCommand Custom", cx, TITLE_Y, 0xFFFFFFFF);

        // ── Tab active underline ───────────────────────────────────────────────
        int tabW = 110, gap = 4;
        int underlineY = TAB_Y + TAB_H + 1;
        if (currentTab == TAB_EDIT)
            ctx.fill(cx - tabW - gap / 2, underlineY, cx - gap / 2, underlineY + 2, 0xFFFFAA00);
        else
            ctx.fill(cx + gap / 2, underlineY, cx + tabW + gap / 2, underlineY + 2, 0xFFFFAA00);

        // ── Full-width separator below tabs ───────────────────────────────────
        ctx.fill(0, underlineY + 2, this.width, underlineY + 3, 0x44FFFFFF);

        // ── Tab content ───────────────────────────────────────────────────────
        if (currentTab == TAB_EDIT) renderEditTab(ctx, mx, my);
        else                         renderListTab(ctx, mx, my);

        // ── Status ────────────────────────────────────────────────────────────
        if (!statusMsg.isEmpty() && System.currentTimeMillis() - statusTime < 4000)
            ctx.centeredText(font, statusMsg, cx, this.height - 46, statusColor);

        // ── Suggestion dropdown – rendered LAST so it floats above everything ──
        if (currentTab == TAB_EDIT && originalField != null
                && originalField.isFocused() && !suggestions.isEmpty()) {
            renderSuggestions(ctx, mx, my);
        }
    }

    // ── Edit tab rendering ────────────────────────────────────────────────────
    private void renderEditTab(GuiGraphicsExtractor ctx, int mx, int my) {
        int cx     = this.width / 2;
        int fieldW = Math.min(155, cx - 18);
        int fieldY = CONTENT_Y + 22;
        int labelY = CONTENT_Y + 10;

        if (editingOriginalKey != null)
            ctx.centeredText(font,
                    "§6Editing: §e/" + editingOriginalKey, cx, CONTENT_Y, 0xFFFFFF55);

        ctx.text(font, "§7Minecraft Command:",
                cx - fieldW - 6, labelY, 0xFFAAAAAA, true);
        ctx.text(font, "§7Custom Command:",
                cx + 6, labelY, 0xFFAAAAAA, true);

        // Help hints (suggestions are rendered separately at the very end)
        int hintBase = fieldY + (editingOriginalKey != null ? 76 : 52);
        ctx.centeredText(font,
                "§8Left: original MC command   |   Right: your custom alias",
                cx, hintBase, 0xFF888888);
        ctx.centeredText(font,
                "§8e.g.  §7/gamemode creative  §8→  §7/creative",
                cx, hintBase + 11, 0xFF888888);
    }

    // ── Suggestion overlay – always on top of everything ─────────────────────
    private void renderSuggestions(GuiGraphicsExtractor ctx, int mx, int my) {
        int cx     = this.width / 2;
        int fieldW = Math.min(155, cx - 18);
        int fieldY = CONTENT_Y + 22;
        int sx     = cx - fieldW - 6;
        int sy     = fieldY + 21;   // just below the text field

        int cnt = Math.min(MAX_SUGG, suggestions.size() - suggestionScroll);
        int dropH = cnt * SUGG_H + (suggestions.size() > MAX_SUGG ? 12 : 2);

        // Draw order = submission order, and this overlay is drawn last
        // (26.4: no pose stack is provided while drawing, and none was needed here).

        // Solid dark background with border
        ctx.fill(sx - 1, sy - 1, sx + fieldW + 1, sy + dropH + 1, 0xFF222222);  // border
        ctx.fill(sx, sy, sx + fieldW, sy + dropH, 0xFF111111);                   // fill

        for (int i = 0; i < cnt; i++) {
            String s  = suggestions.get(i + suggestionScroll);
            int iy    = sy + i * SUGG_H;
            boolean hov = mx >= sx && mx < sx + fieldW && my >= iy && my < iy + SUGG_H;
            if (hov) ctx.fill(sx, iy, sx + fieldW, iy + SUGG_H, 0x66FFFFFF);
            ctx.text(font, "§f/" + s, sx + 3, iy + 3, 0xFFFFFFFF, true);
        }

        if (suggestions.size() > MAX_SUGG) {
            int footerY = sy + cnt * SUGG_H + 2;
            ctx.fill(sx, footerY, sx + fieldW, footerY + 10, 0xFF0A0A0A);
            ctx.text(font,
                    "§8▲▼ scroll  " + (suggestionScroll + 1) + "-"
                            + (suggestionScroll + cnt) + " / " + suggestions.size(),
                    sx + 3, footerY + 2, 0xFF888888, true);
        }
    }

    // ── List tab rendering ────────────────────────────────────────────────────
    private void renderListTab(GuiGraphicsExtractor ctx, int mx, int my) {
        int pw   = panelW();
        int pl   = panelLeft();               // panel left  – truly centred
        int lt   = listTop();
        int lh   = listAreaH();
        int cw   = colW();
        int btnArea  = BTN_W * 2 + BTN_GAP * 3;

        // divider x = pl + PAD + cw + PAD/2  (centre of the 1-px line)
        int divX     = pl + PAD + cw + PAD / 2;
        // button area starts after right column
        int btnStartX = pl + pw - btnArea - PAD + BTN_GAP;

        // ── Column header row ──────────────────────────────────────────────────
        int headerY = CONTENT_Y + 14;  // well below the tab bar separator
        ctx.centeredText(font, "§7Minecraft Command",
                pl + (divX - pl) / 2, headerY, 0xFFAAAAAA);
        ctx.centeredText(font, "§7Custom Command",
                divX + (btnStartX - divX) / 2, headerY, 0xFFAAAAAA);

        // ── Panel background ───────────────────────────────────────────────────
        ctx.fill(pl, lt, pl + pw, lt + lh, 0x88000000);
        // border
        ctx.fill(pl, lt,     pl + pw, lt + 1,  0x66FFFFFF);
        ctx.fill(pl, lt+lh-1, pl+pw, lt+lh,    0x66FFFFFF);
        ctx.fill(pl, lt,     pl + 1, lt + lh,  0x66FFFFFF);
        ctx.fill(pl+pw-1, lt, pl+pw, lt+lh,    0x66FFFFFF);

        if (rows.isEmpty()) {
            ctx.centeredText(font, "§8No command mappings yet.",
                    pl + pw / 2, lt + lh / 2 - 4, 0xFF888888);
            return;
        }

        // ── Scrollable rows ────────────────────────────────────────────────────
        ctx.enableScissor(pl, lt, pl + pw, lt + lh);

        for (int ri = 0; ri < rows.size(); ri++) {
            ListRow row = rows.get(ri);
            int ry = lt + row.yOffset - listScrollPx;
            if (ry + row.height < lt) continue;
            if (ry > lt + lh)         break;

            boolean hov = mx >= pl && mx < pl + pw
                    && my >= Math.max(ry, lt)
                    && my < Math.min(ry + row.height, lt + lh);

            ctx.fill(pl, ry, pl + pw, ry + row.height,
                    hov ? 0x55FFFFFF : (ri % 2 == 0 ? 0x22FFFFFF : 0x0FFFFFFF));

            // vertical divider inside row
            ctx.fill(divX, ry + 2, divX + 1, ry + row.height - 2, 0x66FFFFFF);

            // left column text
            drawWrapped(ctx, "§a/" + row.original,
                    pl + PAD, ry + PAD, cw, 0xFF55FF55);

            // right column text
            drawWrapped(ctx, "§b/" + row.alias,
                    divX + PAD, ry + PAD, cw, 0xFF55FFFF);

            // buttons – vertically centred in row
            int by = ry + (row.height - BTN_H) / 2;

            boolean eHov = mx >= btnStartX && mx < btnStartX + BTN_W && my >= by && my < by + BTN_H;
            ctx.fill(btnStartX, by, btnStartX + BTN_W, by + BTN_H,
                    eHov ? 0xBB226622 : 0x88114411);
            ctx.centeredText(font, "§a✎",
                    btnStartX + BTN_W / 2, by + 3, 0xFF55FF55);

            int dx = btnStartX + BTN_W + BTN_GAP;
            boolean dHov = mx >= dx && mx < dx + BTN_W && my >= by && my < by + BTN_H;
            ctx.fill(dx, by, dx + BTN_W, by + BTN_H,
                    dHov ? 0xBB662222 : 0x88441111);
            ctx.centeredText(font, "§c✖",
                    dx + BTN_W / 2, by + 3, 0xFFFF5555);
        }

        ctx.disableScissor();

        // ── Scrollbar ──────────────────────────────────────────────────────────
        if (totalListH > lh) {
            int sbX   = pl + pw + 2;
            int thumbH = Math.max(16, lh * lh / totalListH);
            int thumbY = lt + (int)((long) listScrollPx * (lh - thumbH) / Math.max(1, totalListH - lh));
            ctx.fill(sbX, lt, sbX + 3, lt + lh, 0x44FFFFFF);
            ctx.fill(sbX, thumbY, sbX + 3, thumbY + thumbH, 0xCCFFFFFF);
        }
    }

    // ── Wrapped text draw ─────────────────────────────────────────────────────
    private void drawWrapped(GuiGraphicsExtractor ctx, String text, int x, int y, int maxW, int col) {
        for (int i = 0; i < wrapLines(text, maxW).size(); i++)
            ctx.text(font, wrapLines(text, maxW).get(i), x, y + i * LINE_H, col, true);
    }

    private final Map<String, List<String>> wrapCache = new HashMap<>();

    private List<String> wrapLines(String text, int maxW) {
        String key = text + "@" + maxW;
        return wrapCache.computeIfAbsent(key, k -> {
            List<String> lines = new ArrayList<>();
            if (font == null || text == null || text.isEmpty()) { lines.add(""); return lines; }
            String[] tokens = text.split("(?<=\\s)|(?=\\s)");
            StringBuilder cur = new StringBuilder();
            for (String t : tokens) {
                String cand = cur + t;
                if (font.width(plain(cand)) > maxW && cur.length() > 0) {
                    lines.add(cur.toString().stripTrailing());
                    cur = new StringBuilder(t.stripLeading());
                } else cur.append(t);
            }
            if (cur.length() > 0) lines.add(cur.toString());
            if (lines.isEmpty()) lines.add("");
            return lines;
        });
    }

    private String plain(String s) { return s.replaceAll("§[0-9a-fk-or]", ""); }

    // ═════════════════════════════════════════════════════════════════════════
    //  Input
    // ═════════════════════════════════════════════════════════════════════════
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        double mx = event.x();
        double my = event.y();
        // suggestion pick
        if (currentTab == TAB_EDIT && originalField != null && originalField.isFocused() && !suggestions.isEmpty()) {
            int cx = this.width / 2, fw = Math.min(155, cx - 18);
            int sx = cx - fw - 6, sy = CONTENT_Y + 22 + 21;
            int cnt = Math.min(MAX_SUGG, suggestions.size() - suggestionScroll);
            for (int i = 0; i < cnt; i++) {
                int iy = sy + i * SUGG_H;
                if (mx >= sx && mx < sx + fw && my >= iy && my < iy + SUGG_H) {
                    originalField.setValue("/" + suggestions.get(i + suggestionScroll));
                    suggestions.clear();
                    return true;
                }
            }
        }
        // list buttons
        if (currentTab == TAB_LIST) {
            int pw = panelW(), pl = panelLeft(), lt = listTop(), lh = listAreaH();
            int btnArea = BTN_W * 2 + BTN_GAP * 3;
            int bsx = pl + pw - btnArea - PAD + BTN_GAP;

            if (mx >= pl && mx < pl + pw && my >= lt && my < lt + lh) {
                for (ListRow row : rows) {
                    int ry = lt + row.yOffset - listScrollPx;
                    if (my < ry || my >= ry + row.height) continue;
                    int by = ry + (row.height - BTN_H) / 2;
                    int dx = bsx + BTN_W + BTN_GAP;
                    if (mx >= bsx && mx < bsx + BTN_W && my >= by && my < by + BTN_H) {
                        editingOriginalKey = row.original; currentTab = TAB_EDIT; rebuild(); return true;
                    }
                    if (mx >= dx && mx < dx + BTN_W && my >= by && my < by + BTN_H) {
                        CommandConfig.removeMapping(row.original);
                        status("§eRemoved: /" + row.original, 0xFFFFFF55);
                        wrapCache.clear(); refreshRows(); return true;
                    }
                }
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double hAmt, double vAmt) {
        if (currentTab == TAB_EDIT && originalField != null && originalField.isFocused() && !suggestions.isEmpty()) {
            suggestionScroll = Math.max(0, Math.min(suggestions.size() - MAX_SUGG,
                    suggestionScroll + (vAmt > 0 ? -1 : 1)));
            return true;
        }
        if (currentTab == TAB_LIST) {
            int lt = listTop(), lh = listAreaH(), pl = panelLeft(), pw = panelW();
            if (mx >= pl && mx < pl + pw && my >= lt && my < lt + lh) {
                int maxS = Math.max(0, totalListH - lh);
                listScrollPx = Math.max(0, Math.min(maxS, listScrollPx + (vAmt > 0 ? -18 : 18)));
                return true;
            }
        }
        return super.mouseScrolled(mx, my, hAmt, vAmt);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.isEscape()) { CommandConfig.save(); assert minecraft != null; minecraft.setScreenAndShow(parent); return true; }
        return super.keyPressed(event);
    }

    // ═════════════════════════════════════════════════════════════════════════
    private void rebuild() {
        clearWidgets(); originalField = null; aliasField = null;
        suggestions.clear(); suggestionScroll = 0; wrapCache.clear();
        if (currentTab == TAB_LIST) refreshRows();
        init();
    }

    @Override public void onClose() { CommandConfig.save(); assert minecraft != null; minecraft.setScreenAndShow(parent); }
    @Override public boolean isPauseScreen() { return false; }
}