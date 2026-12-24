package kg.ecla.themis.columns;

/** Colours of the dots, the same as in theme.css. On white we draw the shadow, on lapis we draw the light. */
enum Palette {
    ON_LAPIS(0x2450f0, 0x86a4ff, 0xffffff, 0xffffff, false),
    ON_WHITE(0xa9c0ff, 0x15298a, 0x0a1747, 0x2450f0, true);

    private static final int SHADES = 256;

    final boolean drawsShadow;
    private final int accent;
    private final int[] shades = new int[SHADES]; // ready colours from the weakest dot to the strongest

    Palette(int low, int middle, int high, int accent, boolean drawsShadow) {
        this.accent = accent;
        this.drawsShadow = drawsShadow;
        for (int i = 0; i < SHADES; i++) {
            double ink = i / (SHADES - 1.0);
            shades[i] = ink < 0.5 ? mix(low, middle, ink * 2) : mix(middle, high, ink * 2 - 1);
        }
    }

    /** @param ink how strong the dot is, 0 to 1; glow adds the accent colour, 0 to 1 */
    int color(double ink, double glow) {
        int color = shades[(int) (ink * (SHADES - 1))];
        return glow <= 0 ? color : mix(color, accent, glow * (0.35 + 0.65 * ink));
    }

    /** Mixes red, green and blue of two colours. */
    private static int mix(int from, int to, double share) {
        int red = mixChannel(from >> 16, to >> 16, share);
        int green = mixChannel(from >> 8, to >> 8, share);
        int blue = mixChannel(from, to, share);
        return red << 16 | green << 8 | blue;
    }

    private static int mixChannel(int from, int to, double share) {
        int a = from & 0xff;
        int b = to & 0xff;
        return (int) Math.round(a + (b - a) * share);
    }
}
