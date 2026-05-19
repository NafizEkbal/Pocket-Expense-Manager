package com.example.pocketexpensemanager;

import android.content.Intent;
import android.net.Uri;
import android.os.Bundle;

import androidx.fragment.app.Fragment;

import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;

public class AboutUsFragment extends Fragment {

    public AboutUsFragment() {

    }

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {

        View view = inflater.inflate(R.layout.fragment_about_us, container, false);

        TextView aboutText = view.findViewById(R.id.about_text);
        String aboutContent = "Hello and welcome to Pocket Expense Manager! I am MD Nafiz Ekbal . My Hometown is Chuadanga . Currently i am living in Rajshahi. I am a CSE student at Rajshahi University of Engineering & Technology (RUET). As the developer behind this app, I am passionate about creating tools that help people manage their finances more effectively.";
        aboutText.setText(aboutContent);

        TextView Telegram = view.findViewById(R.id.Telegram);


        Telegram.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                openUrl("https://t.me/+0ToCbNxgm3Y3ZTc1");
            }
        });

        return view;
    }

    private void openUrl(String url) {
        Intent intent = new Intent(Intent.ACTION_VIEW, Uri.parse(url));
        startActivity(intent);
    }
}
