package sn.tankbattle;

import android.app.Activity;
import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.LinearLayout;
import android.widget.TextView;

public class MainActivity extends Activity {
    boolean enJeu = false;

    @Override
    protected void onCreate(Bundle b) {
        super.onCreate(b);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        menu();
    }

    void menu() {
        enJeu = false;
        LinearLayout l = new LinearLayout(this);
        l.setOrientation(LinearLayout.VERTICAL);
        l.setGravity(Gravity.CENTER);
        l.setBackgroundColor(0xFF1C1C1F);
        l.setPadding(40, 40, 40, 40);

        TextView t = new TextView(this);
        t.setText("Tank Battle\n\nChoisis le nombre de joueurs\n(maintiens ton bouton pour tourner, le char tire tout seul)\n");
        t.setTextColor(Color.WHITE);
        t.setTextSize(20);
        t.setGravity(Gravity.CENTER);
        l.addView(t);

        for (int k = 2; k <= 6; k++) {
            final int n = k;
            Button btn = new Button(this);
            btn.setText(k + " joueurs");
            btn.setOnClickListener(v -> {
                enJeu = true;
                setContentView(new GameView(this, n));
            });
            l.addView(btn);
        }
        setContentView(l);
    }

    @Override
    public void onBackPressed() {
        if (enJeu) menu();
        else super.onBackPressed();
    }
}
