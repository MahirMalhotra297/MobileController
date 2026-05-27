// Built by Mahir Malhotra — First Year IT Student, NIT Kurukshetra
// Built with assistance from AI tools for learning and prototyping
// GitHub: github.com/MahirMalhotra297

package com.mahir.mobilecontroller;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;
import android.view.animation.AlphaAnimation;
import android.view.animation.Animation;
import android.view.animation.AnimationSet;
import android.view.animation.ScaleAnimation;
import android.widget.TextView;
import androidx.appcompat.app.AppCompatActivity;

public class SplashActivity extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);

        // Hide toolbar and go fullscreen
        if (getSupportActionBar() != null) {
            getSupportActionBar().hide();
        }
        getWindow().setFlags(
                android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN,
                android.view.WindowManager.LayoutParams.FLAG_FULLSCREEN);

        setContentView(R.layout.splash_activity);

        TextView tvLogo    = findViewById(R.id.tvLogo);
        TextView tvName    = findViewById(R.id.tvAppName);
        TextView tvTagline = findViewById(R.id.tvTagline);

        // LOGO — scale up + fade in
        AnimationSet logoAnim = new AnimationSet(true);
        ScaleAnimation scale = new ScaleAnimation(
                0.3f, 1f, 0.3f, 1f,
                Animation.RELATIVE_TO_SELF, 0.5f,
                Animation.RELATIVE_TO_SELF, 0.5f);
        scale.setDuration(600);
        AlphaAnimation fadeIn = new AlphaAnimation(0f, 1f);
        fadeIn.setDuration(600);
        logoAnim.addAnimation(scale);
        logoAnim.addAnimation(fadeIn);
        logoAnim.setFillAfter(true);
        tvLogo.startAnimation(logoAnim);
        tvLogo.setVisibility(View.VISIBLE);

        // APP NAME — fade in after logo
        AlphaAnimation nameAnim = new AlphaAnimation(0f, 1f);
        nameAnim.setDuration(500);
        nameAnim.setStartOffset(600);
        nameAnim.setFillAfter(true);
        tvName.startAnimation(nameAnim);

        // TAGLINE — fade in last
        AlphaAnimation tagAnim = new AlphaAnimation(0f, 1f);
        tagAnim.setDuration(400);
        tagAnim.setStartOffset(1000);
        tagAnim.setFillAfter(true);
        tagAnim.setAnimationListener(new Animation.AnimationListener() {
            @Override public void onAnimationStart(Animation a) {}
            @Override public void onAnimationRepeat(Animation a) {}
            @Override public void onAnimationEnd(Animation a) {
                // After animation finishes, go to main controller screen
                new android.os.Handler().postDelayed(() -> {
                    startActivity(new Intent(SplashActivity.this, MainActivity.class));
                    finish();
                    // Smooth transition
                    overridePendingTransition(
                            android.R.anim.fade_in,
                            android.R.anim.fade_out);
                }, 400);
            }
        });
        tvTagline.startAnimation(tagAnim);
    }
}