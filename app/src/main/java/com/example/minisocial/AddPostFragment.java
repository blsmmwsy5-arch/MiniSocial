package com.example.minisocial;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ProgressBar;
import android.widget.Toast;
import androidx.fragment.app.Fragment;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.firestore.FieldValue;
import com.google.firebase.firestore.FirebaseFirestore;
import java.util.HashMap;
import java.util.Map;

public class AddPostFragment extends Fragment {

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_add_post, container, false);

        EditText etPost = view.findViewById(R.id.etPost);
        View btnPublish = view.findViewById(R.id.btnPublish);
        ProgressBar progress = view.findViewById(R.id.progressBar);

        btnPublish.setOnClickListener(v -> {
            String text = etPost.getText().toString().trim();
            FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();

            if (text.isEmpty() || user == null) {
                Toast.makeText(getContext(), "Write something first", Toast.LENGTH_SHORT).show();
                return;
            }

            Map<String, Object> post = new HashMap<>();
            post.put("text", text);
            post.put("userId", user.getUid());
            post.put("authorName", user.getDisplayName());
            post.put("timestamp", FieldValue.serverTimestamp());

            progress.setVisibility(View.VISIBLE);
            btnPublish.setEnabled(false);

            FirebaseFirestore.getInstance().collection("posts").add(post)
                    .addOnCompleteListener(task -> {
                        progress.setVisibility(View.GONE);
                        btnPublish.setEnabled(true);
                        if (task.isSuccessful()) {
                            etPost.setText("");
                        }
                        if (getContext() != null) {
                            Toast.makeText(getContext(),
                                    task.isSuccessful() ? "Post published" : "Publishing failed",
                                    Toast.LENGTH_SHORT).show();
                        }
                    });
        });

        return view;
    }
}