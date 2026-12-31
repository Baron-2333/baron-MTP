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
        int sidebar = w / 2;
        return new CatalogLayout((screenWidth - w) / 2, (screenHeight - h) / 2, w, h, sidebar, compact);
    }

    public Box preview() {
        int top = compact ? 39 : 60;
        int footerSpace = compact ? 39 : 58;
        return new Box(x + sidebar + 4, y + top, width - sidebar - 8, height - top - footerSpace);
    }

    public Box zoomHint() {
        var preview = preview();
        return new Box(preview.x(), preview.y() - 10, preview.w(), 9);
    }

    public Box row(int index) {
        int left = compact ? 23 : 29;
        int rowHeight = compact ? 18 : 21;
        return new Box(x + left, y + (compact ? 39 : 58) + index * (rowHeight + 4), sidebar - left - 2, rowHeight);
    }

    public Box search() {
        return new Box(x + inset(), y + (compact ? 21 : 40), sidebar - inset() * 2, 15);
    }

    public int rowCapacity() {
        Box first = row(0);
        return Math.max(1, (footerY() - first.y() + 2) / (first.h() + 4));
    }

    public int scrollRows(int current, int delta, int items) {
        return (int)Math.clamp((long)current + delta, 0L, Math.max(0, items - rowCapacity()));
    }

    public Box listArea() {
        return new Box(x, row(0).y(), sidebar, footerY() - row(0).y());
    }

    private int footerY() { return y + height - (compact ? 23 : 28); }
    private int footerHeight() { return compact ? 18 : 20; }
    private int inset() { return compact ? 5 : 8; }
    private int gap() { return compact ? 3 : 5; }

    public Box done() {
        int buttonWidth = compact ? 33 : 47;
        return new Box(x + width - inset() - buttonWidth, footerY(), buttonWidth, footerHeight());
    }

    public Box tab(int index) {
        int available = width - 2 * inset() - 4 * gap();
        int start = available * index / 5;
        int end = available * (index + 1) / 5;
        return new Box(x + inset() + start + gap() * index, y + (compact ? 4 : 22),
                end - start, compact ? 14 : 16);
    }

    private Box action(int index) {
        int available = done().x() - (x + inset()) - 3 * gap();
        int start = available * index / 3;
        int end = available * (index + 1) / 3;
        return new Box(x + inset() + start + gap() * index, footerY(), end - start, footerHeight());
    }

    public Box copy() { return action(0); }
    public Box reset() { return action(1); }
    public Box randomize() { return action(2); }
}
