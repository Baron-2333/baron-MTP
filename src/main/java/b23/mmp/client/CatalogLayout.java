package b23.mmp.client;

public record CatalogLayout(int x, int y, int width, int height, int sidebar, boolean compact) {
    public record Box(int x, int y, int w, int h) {
        public int right() { return x + w; }
        public int bottom() { return y + h; }
        public boolean contains(double px, double py) { return px >= x && px < right() && py >= y && py < bottom(); }
    }

    public static CatalogLayout create(int screenWidth, int screenHeight) {
        boolean compact = screenWidth < 280 || screenHeight < 175;
        int margin = compact ? 4 : 6;
        int w = Math.min(414, screenWidth - margin * 2);
        int h = Math.min(252, screenHeight - margin * 2);
        int sidebar = compact ? Math.min(102, w * 43 / 100) : Math.min(158, w / 2 - 6);
        return new CatalogLayout((screenWidth - w) / 2, (screenHeight - h) / 2, w, h, sidebar, compact);
    }

    public Box preview() {
        int top = compact ? 39 : 57;
        int footerSpace = compact ? 39 : 58;
        return new Box(x + sidebar + 3, y + top, width - sidebar - 11, height - top - footerSpace);
    }

    public Box zoomHint() {
        var preview = preview();
        return new Box(preview.x(), preview.y() - 10, preview.w(), 9);
    }

    public Box row(int index) {
        int left = compact ? 23 : 29;
        int rowHeight = compact ? 18 : 21;
        return new Box(x + left, y + (compact ? 25 : 33) + index * (rowHeight + 4), sidebar - left - 2, rowHeight);
    }

    private int footerY() { return y + height - (compact ? 23 : 28); }
    private int footerHeight() { return compact ? 18 : 20; }
    private int inset() { return compact ? 5 : 8; }
    private int gap() { return compact ? 3 : 5; }

    public Box done() {
        int buttonWidth = compact ? 33 : 47;
        return new Box(x + width - inset() - buttonWidth, footerY(), buttonWidth, footerHeight());
    }

    public Box copy() {
        int left = x + inset();
        int room = done().x() - left - gap() * 2;
        return new Box(left, footerY(), Math.min(106, (room + 1) / 2), footerHeight());
    }

    public Box reset() {
        int left = copy().right() + gap();
        return new Box(left, footerY(), Math.min(94, done().x() - gap() - left), footerHeight());
    }
}
