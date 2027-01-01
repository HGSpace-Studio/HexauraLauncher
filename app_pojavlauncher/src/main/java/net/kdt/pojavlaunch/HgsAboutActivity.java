package net.kdt.pojavlaunch;

import android.content.ClipData;
import android.content.ClipboardManager;
import android.content.Context;
import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;
import android.widget.TextView;
import android.widget.Toast;

import androidx.annotation.Nullable;
import androidx.appcompat.app.AppCompatActivity;

public class HgsAboutActivity extends AppCompatActivity {
    @Override
    protected void onCreate(@Nullable Bundle savedInstanceState) {
        HgsThemeManager.applyThemeOverlay(this);
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_hgs_about);
        HgsThemeManager.applyAbout(this);
        TextView version = findViewById(R.id.hgs_about_version);
        version.setText("版本 " + BuildConfig.VERSION_NAME);
        findViewById(R.id.hgs_about_website).setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://www.hgspace.work")));
            } catch (Exception exception) {
                Toast.makeText(this, "www.hgspace.work", Toast.LENGTH_SHORT).show();
            }
        });
        findViewById(R.id.hgs_about_qq1).setOnClickListener(v -> copyGroup("737985666"));
        findViewById(R.id.hgs_about_qq2).setOnClickListener(v -> copyGroup("1104906504"));
        findViewById(R.id.hgs_about_dev).setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://github.com/h0mble")));
            } catch (Exception exception) {
                Toast.makeText(this, "github.com/h0mble", Toast.LENGTH_SHORT).show();
            }
        });
    }

    private void copyGroup(String number) {
        ClipboardManager manager = (ClipboardManager) getSystemService(Context.CLIPBOARD_SERVICE);
        if (manager != null) manager.setPrimaryClip(ClipData.newPlainText("QQ", number));
        Toast.makeText(this, "已复制 QQ 群号：" + number, Toast.LENGTH_SHORT).show();
    }
}
