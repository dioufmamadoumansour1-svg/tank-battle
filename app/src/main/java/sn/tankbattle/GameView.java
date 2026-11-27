package sn.tankbattle;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.RectF;
import android.view.MotionEvent;
import android.view.View;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Iterator;
import java.util.List;

public class GameView extends View {

    static final int W = 800, H = 500;
    static final int[] COL = {0xFFE53935, 0xFF1E88E5, 0xFF43A047, 0xFFFDD835, 0xFF8E24AA, 0xFFFB8C00};

    // ---------- Obus ----------
    static class Obus {
        double x, y, vx, vy, age;
        int proprio;

        Obus(double x, double y, double a, int proprio) {
            this.x = x; this.y = y; this.proprio = proprio;
            vx = Math.cos(a) * 290;
            vy = Math.sin(a) * 290;
        }

        boolean update(double dt) {
            x += vx * dt; y += vy * dt; age += dt;
            if (x < 4 || x > W - 4) vx = -vx;
            if (y < 4 || y > H - 4) vy = -vy;
            return age < 3;
        }
    }

    // ---------- Char ----------
    static class Char {
        double x, y, angle, recharge;
        boolean vivant = true;
        int id;

        Char(int id, double x, double y, double angle) {
            this.id = id; this.x = x; this.y = y; this.angle = angle;
            recharge = 1 + Math.random() * 0.6;
        }

        Obus update(double dt, boolean tourne) {
            if (tourne) angle += 3.2 * dt;
            x += Math.cos(angle) * 70 * dt;
            y += Math.sin(angle) * 70 * dt;
            if (x < 16 || x > W - 16 || y < 16 || y > H - 16) {
                x = Math.max(16, Math.min(W - 16, x));
                y = Math.max(16, Math.min(H - 16, y));
                angle = Math.atan2(H / 2.0 - y, W / 2.0 - x) + (Math.random() - 0.5);
            }
            recharge -= dt;
            if (recharge <= 0) {
                recharge = 1.4;
                return new Obus(x + Math.cos(angle) * 24, y + Math.sin(angle) * 24, angle, id);
            }
            return null;
        }
    }

    final int n;
    final boolean[] hold;
    final int[] scores;
    final List<Char> chars = new ArrayList<>();
    final List<Obus> obus = new ArrayList<>();
    final Paint p = new Paint(Paint.ANTI_ALIAS_FLAG);
    RectF[] zones;
    float sc, oy;
    String msg = "";
    double pause = 0;
    long last = System.nanoTime();

    public GameView(Context c, int n) {
        super(c);
        this.n = n;
        hold = new boolean[n];
        scores = new int[n];
        manche();
    }

    void manche() {
        chars.clear();
        obus.clear();
        msg = "";
        pause = 0;
        for (int i = 0; i < n; i++) {
            double a = Math.PI * 2 * i / n;
            chars.add(new Char(i, W / 2.0 + Math.cos(a) * 300, H / 2.0 + Math.sin(a) * 180, a + Math.PI));
        }
    }

    @Override
    protected void onSizeChanged(int w, int h, int ow, int oh) {
        sc = w / (float) W;
        float ah = H * sc;
        int bas = Math.min(n, 3), haut = n - bas;
        oy = haut > 0 ? (h - ah) / 2f : 0;
        zones = new RectF[n];
        for (int i = 0; i < n; i++) {
            if (i < 3) zones[i] = new RectF(i * w / (float) bas, oy + ah, (i + 1) * w / (float) bas, h);
            else zones[i] = new RectF((i - 3) * w / (float) haut, 0, (i - 2) * w / (float) haut, oy);
        }
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        int act = e.getActionMasked();
        Arrays.fill(hold, false);
        if (act == MotionEvent.ACTION_CANCEL) return true;
        int part = (act == MotionEvent.ACTION_UP || act == MotionEvent.ACTION_POINTER_UP) ? e.getActionIndex() : -1;
        for (int k = 0; k < e.getPointerCount(); k++) {
            if (k == part) continue;
            for (int i = 0; i < n; i++) if (zones[i].contains(e.getX(k), e.getY(k))) hold[i] = true;
        }
        return true;
    }

    void update(double dt) {
        if (pause > 0) {
            pause -= dt;
            if (pause <= 0) manche();
            return;
        }
        for (Char c : chars) {
            if (!c.vivant) continue;
            Obus o = c.update(dt, hold[c.id]);
            if (o != null) obus.add(o);
        }
        Iterator<Obus> it = obus.iterator();
        while (it.hasNext()) {
            Obus o = it.next();
            if (!o.update(dt)) { it.remove(); continue; }
            for (Char c : chars) {
                boolean immunise = c.id == o.proprio && o.age < 0.3;
                if (c.vivant && !immunise && Math.hypot(c.x - o.x, c.y - o.y) < 15) {
                    c.vivant = false;
                    it.remove();
                    break;
                }
            }
        }
        int vivants = 0, dernier = -1;
        for (Char c : chars) if (c.vivant) { vivants++; dernier = c.id; }
        if (vivants <= 1) {
            if (vivants == 1) { scores[dernier]++; msg = "Joueur " + (dernier + 1) + " gagne !"; }
            else msg = "Egalite !";
            pause = 2.2;
        }
    }

    @Override
    protected void onDraw(Canvas c) {
        long now = System.nanoTime();
        double dt = Math.min(0.05, (now - last) / 1e9);
        last = now;
        update(dt);

        c.drawColor(0xFF1C1C1F);

        // zones tactiles
        p.setTextAlign(Paint.Align.CENTER);
        for (int i = 0; i < n; i++) {
            RectF z = zones[i];
            p.setStyle(Paint.Style.FILL);
            p.setColor(COL[i]);
            c.drawRoundRect(z.left + 8, z.top + 8, z.right - 8, z.bottom - 8, 30, 30, p);
            if (hold[i]) {
                p.setColor(0x66FFFFFF);
                c.drawRoundRect(z.left + 8, z.top + 8, z.right - 8, z.bottom - 8, 30, 30, p);
            }
            c.save();
            if (i >= 3) c.rotate(180, z.centerX(), z.centerY());
            p.setColor(0xFF111111);
            p.setTextSize(64);
            c.drawText("J" + (i + 1), z.centerX(), z.centerY(), p);
            p.setTextSize(34);
            c.drawText("TOURNER", z.centerX(), z.centerY() + 56, p);
            c.restore();
        }

        // arene
        c.save();
        c.translate(0, oy);
        c.scale(sc, sc);
        c.clipRect(0, 0, W, H);
        p.setColor(0xFF2F3B2F);
        c.drawRect(0, 0, W, H, p);

        for (Char t : chars) {
            if (!t.vivant) continue;
            c.save();
            c.translate((float) t.x, (float) t.y);
            c.rotate((float) Math.toDegrees(t.angle));
            p.setColor(0xFF222222);
            c.drawRect(-15, -13, 15, -7, p);
            c.drawRect(-15, 7, 15, 13, p);
            p.setColor(COL[t.id]);
            c.drawRect(-13, -8, 13, 8, p);
            p.setColor(0xFFDDDDDD);
            c.drawRect(0, -3, 24, 3, p);
            c.restore();
        }
        p.setColor(0xFFFFFFFF);
        for (Obus o : obus) c.drawCircle((float) o.x, (float) o.y, 4, p);

        p.setTextAlign(Paint.Align.LEFT);
        p.setTextSize(22);
        for (int i = 0; i < n; i++) {
            p.setColor(COL[i]);
            c.drawText("J" + (i + 1) + ": " + scores[i], 12 + i * 125, 30, p);
        }
        if (!msg.isEmpty()) {
            p.setColor(0xFFFFFFFF);
            p.setTextAlign(Paint.Align.CENTER);
            p.setTextSize(40);
            c.drawText(msg, W / 2f, H / 2f, p);
        }
        c.restore();

        postInvalidateOnAnimation();
    }
}
