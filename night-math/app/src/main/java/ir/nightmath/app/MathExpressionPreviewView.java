package ir.nightmath.app;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Color;
import android.graphics.RectF;
import android.view.View;

import java.util.ArrayList;
import java.util.List;

/**
 * Offline visual renderer for the calculator's structural expression syntax.
 * Fractions, powers and square roots are laid out as mathematical notation.
 * The editable source remains in the adjacent EditText.
 */
public final class MathExpressionPreviewView extends View {
    private static final int BACKGROUND = Color.rgb(25, 20, 34);
    private static final int FOREGROUND = Color.rgb(247, 240, 255);
    private static final int ACCENT = Color.rgb(190, 135, 245);
    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint linePaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private String expression = "";
    private float baseSize;

    private static final class Node {
        static final int TEXT = 0, FRACTION = 1, POWER = 2, ROOT = 3;
        int type;
        String text;
        Node first;
        Node second;
        float width, ascent, descent;
    }

    public MathExpressionPreviewView(Context context) {
        super(context);
        float density = getResources().getDisplayMetrics().density;
        baseSize = 27f * density;
        setMinimumHeight((int)(112f * density));
        paint.setColor(FOREGROUND);
        paint.setTextSize(baseSize);
        paint.setTextAlign(Paint.Align.LEFT);
        paint.setTypeface(android.graphics.Typeface.create("serif", android.graphics.Typeface.NORMAL));
        linePaint.setColor(ACCENT);
        linePaint.setStrokeWidth(Math.max(1.5f, density * 1.5f));
        linePaint.setStrokeCap(Paint.Cap.SQUARE);
        setBackgroundColor(BACKGROUND);
        setLayerType(View.LAYER_TYPE_SOFTWARE, null);
    }

    public void setExpression(String value) {
        String next = value == null ? "" : value;
        if (!next.equals(expression)) {
            expression = next;
            invalidate();
        }
    }

    @Override protected void onDraw(Canvas canvas) {
        super.onDraw(canvas);
        canvas.drawColor(BACKGROUND);
        float density = getResources().getDisplayMetrics().density;
        float pad = 12f * density;
        String source = expression.trim();
        if (source.length() == 0) {
            paint.setTextSize(15f * density);
            paint.setColor(Color.rgb(135, 125, 150));
            canvas.drawText("کسر، توان و رادیکال به شکل ریاضی نمایش داده می‌شوند",
                    pad, getHeight() / 2f + paint.getTextSize() * .35f, paint);
            paint.setTextSize(baseSize);
            paint.setColor(FOREGROUND);
            return;
        }

        Node root = parseSequence(source);
        measure(root, 1f);
        float available = Math.max(1f, getWidth() - 2f * pad);
        float scale = root.width > available ? available / root.width : 1f;
        scale = Math.max(.42f, scale);
        float totalHeight = (root.ascent + root.descent) * scale;
        float top = Math.max(5f * density, (getHeight() - totalHeight) / 2f);
        float baseline = top + root.ascent * scale;

        canvas.save();
        canvas.translate(pad, baseline);
        canvas.scale(scale, scale);
        drawNode(canvas, root, 0f, 0f, 1f);
        canvas.restore();
    }

    private Node parseSequence(String source) {
        List<Node> nodes = new ArrayList<>();
        StringBuilder plain = new StringBuilder();
        int i = 0;
        while (i < source.length()) {
            Node structured = null;
            int end = i;
            if (source.charAt(i) == '√' && i + 1 < source.length()
                    && source.charAt(i + 1) == '(') {
                int close = matchingParen(source, i + 1);
                if (close > i) {
                    structured = new Node();
                    structured.type = Node.ROOT;
                    structured.first = parseSequence(source.substring(i + 2, close));
                    end = close + 1;
                }
            } else if (source.charAt(i) == '(' && i + 1 < source.length()
                    && source.charAt(i + 1) == '(') {
                int baseClose = matchingParen(source, i + 1);
                if (baseClose > i && baseClose + 2 < source.length()
                        && (source.charAt(baseClose + 1) == '/' || source.charAt(baseClose + 1) == '^')
                        && source.charAt(baseClose + 2) == '(') {
                    int valueClose = matchingParen(source, baseClose + 2);
                    if (valueClose > baseClose && valueClose + 1 < source.length()
                            && source.charAt(valueClose + 1) == ')') {
                        structured = new Node();
                        structured.type = source.charAt(baseClose + 1) == '/' ? Node.FRACTION : Node.POWER;
                        structured.first = parseSequence(source.substring(i + 2, baseClose));
                        structured.second = parseSequence(source.substring(baseClose + 3, valueClose));
                        end = valueClose + 2;
                    }
                }
            }
            if (structured != null) {
                flushText(nodes, plain);
                nodes.add(structured);
                i = end;
            } else {
                plain.append(source.charAt(i));
                i++;
            }
        }
        flushText(nodes, plain);
        if (nodes.size() == 1) return nodes.get(0);
        Node sequence = new Node();
        sequence.type = Node.TEXT;
        sequence.text = "";
        sequence.first = null;
        sequence.second = null;
        sequenceList.put(sequence, nodes);
        return sequence;
    }

    // A sequence node is measured and drawn from this identity map.
    private final java.util.IdentityHashMap<Node, List<Node>> sequenceList =
            new java.util.IdentityHashMap<>();

    private void flushText(List<Node> nodes, StringBuilder text) {
        if (text.length() == 0) return;
        Node node = new Node();
        node.type = Node.TEXT;
        node.text = text.toString();
        nodes.add(node);
        text.setLength(0);
    }

    private int matchingParen(String source, int open) {
        if (open < 0 || open >= source.length() || source.charAt(open) != '(') return -1;
        int depth = 0;
        for (int i = open; i < source.length(); i++) {
            char c = source.charAt(i);
            if (c == '(') depth++;
            else if (c == ')' && --depth == 0) return i;
        }
        return -1;
    }

    private void measure(Node node, float scale) {
        if (node == null) return;
        paint.setTextSize(baseSize * scale);
        Paint.FontMetrics fm = paint.getFontMetrics();
        if (node.type == Node.TEXT) {
            List<Node> children = sequenceList.get(node);
            if (children != null) {
                node.width = 0f;
                node.ascent = 0f;
                node.descent = 0f;
                for (Node child : children) {
                    measure(child, scale);
                    node.width += child.width;
                    node.ascent = Math.max(node.ascent, child.ascent);
                    node.descent = Math.max(node.descent, child.descent);
                }
            } else {
                node.width = paint.measureText(node.text == null ? "" : node.text);
                node.ascent = -fm.ascent;
                node.descent = fm.descent;
            }
            return;
        }
        measure(node.first, scale * (node.type == Node.ROOT ? 1f : .78f));
        if (node.second != null) measure(node.second, scale * (node.type == Node.POWER ? .62f : .78f));
        float fractionPad = baseSize * scale * .16f;
        float gap = baseSize * scale * .12f;
        if (node.type == Node.FRACTION) {
            node.width = Math.max(node.first.width, node.second.width) + fractionPad * 2f;
            node.ascent = node.first.ascent + node.first.descent + gap + baseSize * scale * .05f;
            node.descent = node.second.ascent + node.second.descent + gap + baseSize * scale * .05f;
        } else if (node.type == Node.POWER) {
            node.width = node.first.width + node.second.width;
            node.ascent = Math.max(node.first.ascent, node.second.ascent + baseSize * scale * .48f);
            node.descent = node.first.descent;
        } else {
            float radicalWidth = paint.measureText("√");
            node.width = radicalWidth + node.first.width + fractionPad * .35f;
            node.ascent = Math.max(node.first.ascent + baseSize * scale * .12f, baseSize * scale * .72f);
            node.descent = node.first.descent;
        }
    }

    private void drawNode(Canvas canvas, Node node, float x, float baseline, float scale) {
        if (node == null) return;
        paint.setTextSize(baseSize * scale);
        paint.setColor(FOREGROUND);
        List<Node> children = node.type == Node.TEXT ? sequenceList.get(node) : null;
        if (children != null) {
            float cursor = x;
            for (Node child : children) {
                drawNode(canvas, child, cursor, baseline, scale);
                cursor += child.width;
            }
            return;
        }
        if (node.type == Node.TEXT) {
            canvas.drawText(node.text == null ? "" : node.text, x, baseline, paint);
            return;
        }
        float localSize = baseSize * scale;
        if (node.type == Node.FRACTION) {
            float childScale = scale * .78f;
            float pad = localSize * .16f;
            float gap = localSize * .12f;
            float numHeight = node.first.ascent + node.first.descent;
            float denHeight = node.second.ascent + node.second.descent;
            float numBaseline = baseline - gap - localSize * .05f - node.first.descent;
            float denBaseline = baseline + gap + localSize * .05f + node.second.ascent;
            drawNode(canvas, node.first, x + (node.width - node.first.width) / 2f,
                    numBaseline, childScale);
            drawNode(canvas, node.second, x + (node.width - node.second.width) / 2f,
                    denBaseline, childScale);
            canvas.drawLine(x + pad * .35f, baseline, x + node.width - pad * .35f,
                    baseline, linePaint);
            return;
        }
        if (node.type == Node.POWER) {
            float childScale = scale * .78f;
            drawNode(canvas, node.first, x, baseline, childScale);
            drawNode(canvas, node.second, x + node.first.width,
                    baseline - localSize * .48f, scale * .62f);
            return;
        }
        float radicalWidth = paint.measureText("√");
        canvas.drawText("√", x, baseline, paint);
        float radicandX = x + radicalWidth;
        drawNode(canvas, node.first, radicandX, baseline, scale);
        linePaint.setStrokeWidth(Math.max(1f, localSize * .055f));
        float barY = baseline - node.first.ascent - localSize * .08f;
        canvas.drawLine(radicandX, barY, x + node.width, barY, linePaint);
        linePaint.setStrokeWidth(Math.max(1.5f, getResources().getDisplayMetrics().density * 1.5f));
    }
}
