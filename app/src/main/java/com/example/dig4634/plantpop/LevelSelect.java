package com.example.dig4634.plantpop;

import android.content.Intent;
import android.os.Bundle;
import android.view.View;

import androidx.activity.EdgeToEdge;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowInsetsCompat;

public class LevelSelect extends AppCompatActivity {

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        EdgeToEdge.enable(this);
        setContentView(R.layout.activity_level_select);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });
    }

    public void onClick(View view) {
        int levelSelected = 1;
        if (view.getId() == R.id.level1) {
            levelSelected = 1;
        } else if (view.getId() == R.id.level2) {
            levelSelected = 2;
        } else if (view.getId() == R.id.level3) {
            levelSelected = 3;
        } else if (view.getId() == R.id.level4) {
            levelSelected = 4;
        } else if (view.getId() == R.id.level5) {
            levelSelected = 5;
        } else if (view.getId() == R.id.level6) {
            levelSelected = 6;
        } else if (view.getId() == R.id.level7) {
            levelSelected = 7;
        } else if (view.getId() == R.id.level8) {
            levelSelected = 8;
        } else if (view.getId() == R.id.level9) {
            levelSelected = 9;
        } else if (view.getId() == R.id.level10) {
            levelSelected = 10;
        }

        Intent intent = new Intent(this, LevelActivity.class);
        intent.putExtra("LEVEL_NUMBER", levelSelected); // pass level
        startActivity(intent);
    }
}