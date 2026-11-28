package dev.sakura.gui;

import com.mojang.blaze3d.platform.InputConstants;
import dev.sakura.config.SakuraConfig;
import dev.sakura.module.Module;
import dev.sakura.module.ModuleManager;
import dev.sakura.module.Setting;
import net.minecraft.ChatFormatting;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Properties;
import java.util.Set;

/**
 * Click GUI (Right Shift): a top bar with search, and one draggable panel per category.
 * Left-click a module to toggle it, right-click to show its settings. Numeric settings are
 * sliders, the rest are selectors (left-click next, right-click previous). Drag a panel header
 * to move it, right-click a header to collapse it. Positions are saved with the settings.
 */
public final class SakuraScreen extends net.minecraft.client.gui.screens.Screen {
	// Palette
	private static final int BG = 0xE6111115;
	private static final int HEADER_BG = 0xF0191920;
	private static final int ROW_BG = 0xFF1C1C23;
	private static final int ROW_HOVER = 0xFF25252E;
	private static final int FIELD_BG = 0xFF26262F;
	private static final int PINK = 0xFFF472B6;
	private static final int PINK_TEXT = 0xFFF9A8D4;
	private static final int TEXT = 0xFFE4E4EA;
	private static final int MUTED = 0xFF8E8E9A;
	private static final int TRACK_OFF = 0xFF3A3A45;

	// Geometry (GUI-scaled pixels)
	private static final int PANEL_W = 118;
	private static final int PANEL_GAP = 8;
	private static final int HEADER_H = 20;
	private static final int ROW_H = 17;
	private static final int BAR_Y = 8;
	private static final int BAR_H = 24;
	private static final int PANELS_Y = 42;
	private static final int SEARCH_W = 118;

	private static final Map<Module.Category, int[]> POS = new EnumMap<>(Module.Category.class);
	private static final Set<Module.Category> COLLAPSED = new HashSet<>();
	private static final Set<Module> EXPANDED = new HashSet<>();
	private static final Map<Module, Float> SWITCH_ANIM = new HashMap<>();

	private enum Kind { HEADER, MODULE, SLIDER, CYCLE }

	private record El(Kind kind, int x, int y, int w, int h, Module.Category cat, Module module, Setting<?> setting) {
		boolean contains(double mx, double my) { return mx >= x && mx < x + w && my >= y && my < y + h; }
	}

	private final List<El> elements = new ArrayList<>();
	private EditBox search;
	private Module.Category dragging;
	private int dragOffX, dragOffY;
	private El sliding;
	private long lastFrameNanos;

	public SakuraScreen() {
		super(Component.literal("SakuraMod"));
	}

	// ---------------------------------------------------------------- layout persistence

	public static void loadLayout(Properties p) {
		for (Module.Category c : Module.Category.values()) {
			String x = p.getProperty("gui." + c.name() + ".x");
			String y = p.getProperty("gui." + c.name() + ".y");
			try {
				if (x != null && y != null) POS.put(c, new int[] {Integer.parseInt(x), Integer.parseInt(y)});
			} catch (NumberFormatException ignored) {
				// keep default position
			}
			if ("true".equals(p.getProperty("gui." + c.name() + ".collapsed"))) COLLAPSED.add(c);
		}
	}

	public static void saveLayout(Properties p) {
		for (Map.Entry<Module.Category, int[]> e : POS.entrySet()) {
			p.setProperty("gui." + e.getKey().name() + ".x", String.valueOf(e.getValue()[0]));
			p.setProperty("gui." + e.getKey().name() + ".y", String.valueOf(e.getValue()[1]));
		}
		for (Module.Category c : Module.Category.values()) {
			p.setProperty("gui." + c.name() + ".collapsed", String.valueOf(COLLAPSED.contains(c)));
		}
	}

	// ---------------------------------------------------------------- setup

	@Override
	protected void init() {
		Module.Category[] cats = Module.Category.values();
		int total = cats.length * PANEL_W + (cats.length - 1) * PANEL_GAP;
		int perRow = total <= width - 8 ? cats.length : Math.max(1, (width - 8 + PANEL_GAP) / (PANEL_W + PANEL_GAP));
		int rowW = perRow * PANEL_W + (perRow - 1) * PANEL_GAP;
		for (int i = 0; i < cats.length; i++) {
			if (POS.containsKey(cats[i])) continue;
			int col = i % perRow;
			int row = i / perRow;
			POS.put(cats[i], new int[] {(width - rowW) / 2 + col * (PANEL_W + PANEL_GAP), PANELS_Y + row * 160});
		}

		int barW = barWidth();
		int barX = (width - barW) / 2;
		String old = search == null ? "" : search.getValue();
		search = new EditBox(font, barX + barW - SEARCH_W - 6 + 14, BAR_Y + 7, SEARCH_W - 18, 12, Component.literal("Search"));
		search.setBordered(false);
		search.setMaxLength(32);
		search.setTextColor(TEXT);
		search.setHint(Component.literal("Search modules...").withStyle(ChatFormatting.DARK_GRAY));
		search.setValue(old);
		addRenderableWidget(search);
	}

	private int barWidth() {
		int n = Module.Category.values().length;
		return Math.min(width - 8, n * PANEL_W + (n - 1) * PANEL_GAP);
	}

	private List<Module> visibleModules(Module.Category cat) {
		String q = search == null ? "" : search.getValue().trim().toLowerCase(Locale.ROOT);
		List<Module> out = new ArrayList<>();
		for (Module m : ModuleManager.ALL) {
			if (m.category() == cat && (q.isEmpty() || m.name().toLowerCase(Locale.ROOT).contains(q))) out.add(m);
		}
		return out;
	}

	/** Rebuilds clickable element rectangles; returns each panel's bottom y. */
	private Map<Module.Category, Integer> layout() {
		elements.clear();
		Map<Module.Category, Integer> bottoms = new EnumMap<>(Module.Category.class);
		for (Module.Category cat : Module.Category.values()) {
			int[] p = POS.get(cat);
			p[0] = Math.max(0, Math.min(width - PANEL_W, p[0]));
			p[1] = Math.max(0, Math.min(height - HEADER_H, p[1]));
			int x = p[0];
			int y = p[1];
			elements.add(new El(Kind.HEADER, x, y, PANEL_W, HEADER_H, cat, null, null));
			int cy = y + HEADER_H + 3;
			if (!COLLAPSED.contains(cat)) {
				for (Module m : visibleModules(cat)) {
					elements.add(new El(Kind.MODULE, x + 4, cy, PANEL_W - 8, ROW_H, cat, m, null));
					int sy = cy + ROW_H;
					if (EXPANDED.contains(m)) {
						for (Setting<?> s : m.settings()) {
							if (s.isNumeric()) {
								elements.add(new El(Kind.SLIDER, x + 10, sy, PANEL_W - 20, 20, cat, m, s));
								sy += 20;
							} else {
								elements.add(new El(Kind.CYCLE, x + 10, sy + 1, PANEL_W - 20, 13, cat, m, s));
								sy += 16;
							}
						}
						sy += 3;
					}
					cy = sy + 3;
				}
			}
			bottoms.put(cat, cy + 1);
		}
		return bottoms;
	}

	// ---------------------------------------------------------------- rendering

	@Override
	public void extractBackground(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		// No blur or dim: the world stays visible behind the panels.
	}

	@Override
	public void extractRenderState(GuiGraphicsExtractor g, int mouseX, int mouseY, float partialTick) {
		long now = System.nanoTime();
		float dt = lastFrameNanos == 0 ? 0f : Math.min(0.1f, (now - lastFrameNanos) / 1e9f);
		lastFrameNanos = now;

		drawTopBar(g);
		Map<Module.Category, Integer> bottoms = layout();

		for (Module.Category cat : Module.Category.values()) {
			int[] p = POS.get(cat);
			Draw.roundRect(g, p[0], p[1], PANEL_W, bottoms.get(cat) - p[1], 4, BG);
		}
		for (El el : elements) {
			switch (el.kind()) {
				case HEADER -> drawHeader(g, el);
				case MODULE -> drawModule(g, el, mouseX, mouseY, dt);
				case SLIDER -> drawSlider(g, el);
				case CYCLE -> drawCycle(g, el, mouseX, mouseY);
			}
		}

		String hint = "Left-click: toggle  •  Right-click: settings  •  Drag headers to move";
		g.centeredText(font, hint, width / 2, height - 12, 0xAA9A9AA6);

		super.extractRenderState(g, mouseX, mouseY, partialTick); // search box
	}

	private void drawTopBar(GuiGraphicsExtractor g) {
		int barW = barWidth();
		int x = (width - barW) / 2;
		Draw.roundRect(g, x, BAR_Y, barW, BAR_H, 4, BG);
		Component title = Component.literal("SAKURA").withStyle(ChatFormatting.BOLD);
		g.text(font, title, x + 10, BAR_Y + 8, PINK_TEXT, false);
		int tx = x + 10 + font.width(title);
		g.text(font, "  |  26.3", tx, BAR_Y + 8, MUTED, false);
		tx += font.width("  |  26.3") + 16;
		g.text(font, "Modules", tx, BAR_Y + 8, TEXT, false);
		g.fill(tx - 2, BAR_Y + BAR_H - 3, tx + font.width("Modules") + 2, BAR_Y + BAR_H - 1, PINK);

		int sx = x + barW - SEARCH_W - 6;
		Draw.roundRect(g, sx, BAR_Y + 4, SEARCH_W, BAR_H - 8, 3, FIELD_BG);
		g.text(font, "⌕", sx + 4, BAR_Y + 8, MUTED, false);
	}

	private void drawHeader(GuiGraphicsExtractor g, El el) {
		Draw.roundRect(g, el.x(), el.y(), el.w(), el.h(), 4, HEADER_BG);
		g.fill(el.x(), el.y() + el.h() - 4, el.x() + el.w(), el.y() + el.h(), HEADER_BG); // square bottom edge
		String icon = switch (el.cat()) {
			case COMBAT -> "⚔";
			case RENDER -> "◉";
			case MOVEMENT -> "»";
			case WORLD -> "▣";
		};
		g.text(font, icon, el.x() + 7, el.y() + 6, PINK, false);
		Component name = Component.literal(el.cat().name()).withStyle(ChatFormatting.BOLD);
		g.text(font, name, el.x() + 19, el.y() + 6, TEXT, false);
		String chevron = COLLAPSED.contains(el.cat()) ? "▸" : "▾";
		g.text(font, chevron, el.x() + el.w() - 12, el.y() + 6, MUTED, false);
	}

	private void drawModule(GuiGraphicsExtractor g, El el, int mx, int my, float dt) {
		Module m = el.module();
		int boxH = el.h();
		if (EXPANDED.contains(m)) {
			for (El other : elements) {
				if (other.module() == m && other.kind() != Kind.MODULE) boxH = Math.max(boxH, other.y() + other.h() - el.y() + 3);
			}
		}
		boolean hover = el.contains(mx, my);
		Draw.roundRect(g, el.x(), el.y(), el.w(), boxH, 3, hover ? ROW_HOVER : ROW_BG);
		g.text(font, m.name(), el.x() + 6, el.y() + 5, m.isEnabled() && !m.isHold() ? TEXT : 0xFFC8C8D0, false);
		if (!m.settings().isEmpty()) {
			g.text(font, EXPANDED.contains(m) ? "−" : "+", el.x() + 6 + font.width(m.name()) + 4, el.y() + 5, 0xFF5E5E6A, false);
		}

		if (m.isHold()) {
			String k = "hold " + m.key().getTranslatedKeyMessage().getString();
			g.text(font, k, el.x() + el.w() - 6 - font.width(k), el.y() + 5, MUTED, false);
			return;
		}
		float target = m.isEnabled() ? 1f : 0f;
		float t = SWITCH_ANIM.getOrDefault(m, target);
		t += Math.signum(target - t) * Math.min(Math.abs(target - t), dt * 8f);
		SWITCH_ANIM.put(m, t);

		int sw = 18, sh = 9;
		int sx = el.x() + el.w() - sw - 5;
		int sy = el.y() + (el.h() - sh) / 2;
		Draw.roundRect(g, sx, sy, sw, sh, 4, Draw.lerpColor(TRACK_OFF, PINK, t));
		int knob = 7;
		int kx = sx + 1 + Math.round((sw - knob - 2) * t);
		Draw.roundRect(g, kx, sy + 1, knob, knob, 3, Draw.lerpColor(0xFF9A9AA6, 0xFFFFFFFF, t));
	}

	private void drawSlider(GuiGraphicsExtractor g, El el) {
		Setting<?> s = el.setting();
		g.text(font, s.name() + ": " + s.get(), el.x(), el.y() + 2, MUTED, false);
		int ty = el.y() + 13;
		g.fill(el.x(), ty, el.x() + el.w(), ty + 2, TRACK_OFF);
		float frac = s.size() <= 1 ? 1f : s.index() / (float) (s.size() - 1);
		int kx = el.x() + Math.round((el.w() - 6) * frac);
		g.fill(el.x(), ty, kx + 3, ty + 2, PINK);
		Draw.roundRect(g, kx, ty - 2, 6, 6, 3, 0xFFFFFFFF);
	}

	private void drawCycle(GuiGraphicsExtractor g, El el, int mx, int my) {
		Setting<?> s = el.setting();
		Draw.roundRect(g, el.x(), el.y(), el.w(), el.h(), 3, el.contains(mx, my) ? 0xFF2E2E38 : FIELD_BG);
		String shown = font.plainSubstrByWidth(s.display(), el.w() - 16);
		g.text(font, shown, el.x() + 5, el.y() + 3, s.isAction() ? PINK_TEXT : TEXT, false);
		g.text(font, s.isAction() ? "↑" : "▾", el.x() + el.w() - 9, el.y() + 3, MUTED, false);
	}

	// ---------------------------------------------------------------- input

	@Override
	public boolean mouseClicked(MouseButtonEvent e, boolean doubleClick) {
		if (search != null && search.isMouseOver(e.x(), e.y())) return super.mouseClicked(e, doubleClick);
		setFocused(null);
		if (search != null) search.setFocused(false);
		boolean left = e.button() == InputConstants.MOUSE_BUTTON_LEFT;
		boolean right = e.button() == InputConstants.MOUSE_BUTTON_RIGHT;
		layout();
		for (int i = elements.size() - 1; i >= 0; i--) {
			El el = elements.get(i);
			if (!el.contains(e.x(), e.y())) continue;
			switch (el.kind()) {
				case HEADER -> {
					if (left) {
						dragging = el.cat();
						dragOffX = (int) e.x() - el.x();
						dragOffY = (int) e.y() - el.y();
					} else if (right && !COLLAPSED.remove(el.cat())) {
						COLLAPSED.add(el.cat());
					}
				}
				case MODULE -> {
					Module m = el.module();
					if (left && !m.isHold()) m.toggle();
					else if (right && !m.settings().isEmpty() && !EXPANDED.remove(m)) EXPANDED.add(m);
				}
				case SLIDER -> {
					sliding = el;
					slideTo(el, e.x());
				}
				case CYCLE -> {
					if (left) el.setting().cycle();
					else if (right) el.setting().cycleBack();
					el.module().onSettingChanged();
				}
			}
			return true;
		}
		return super.mouseClicked(e, doubleClick);
	}

	@Override
	public boolean mouseDragged(MouseButtonEvent e, double dx, double dy) {
		if (dragging != null) {
			POS.get(dragging)[0] = (int) e.x() - dragOffX;
			POS.get(dragging)[1] = (int) e.y() - dragOffY;
			return true;
		}
		if (sliding != null) {
			slideTo(sliding, e.x());
			return true;
		}
		return super.mouseDragged(e, dx, dy);
	}

	@Override
	public boolean mouseReleased(MouseButtonEvent e) {
		dragging = null;
		sliding = null;
		return super.mouseReleased(e);
	}

	private void slideTo(El el, double mx) {
		Setting<?> s = el.setting();
		double frac = (mx - el.x()) / Math.max(1, el.w());
		if (s.setIndex((int) Math.round(frac * (s.size() - 1)))) el.module().onSettingChanged();
	}

	@Override
	public void onClose() {
		SakuraConfig.save();
		super.onClose();
	}

	@Override
	public boolean isPauseScreen() {
		return false;
	}
}
