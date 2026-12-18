package com.example.minisocial;

import android.app.Activity;
import android.content.Context;
import android.content.Intent;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.net.Uri;
import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.ImageView;
import android.widget.ProgressBar;
import android.widget.TextView;
import android.widget.Toast;
import androidx.fragment.app.Fragment;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.auth.UserProfileChangeRequest;
import com.google.firebase.firestore.DocumentReference;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.SetOptions;
import org.json.JSONObject;
import java.io.ByteArrayOutputStream;
import java.io.DataOutputStream;
import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.HashMap;
import java.util.Map;

public class ProfileFragment extends Fragment {

    // Cloudinary settings (free image hosting)
    private static final String CLOUD_NAME = "lavjmphh";
    private static final String UPLOAD_PRESET = "minisocial_upload";

    private DocumentReference profile;
    private ImageView ivPhoto;
    private ProgressBar progress;
    private FirebaseUser user;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_profile, container, false);
        ivPhoto = view.findViewById(R.id.ivPhoto);
        progress = view.findViewById(R.id.progressBar);
        EditText etName = view.findViewById(R.id.etName);
        EditText etBio = view.findViewById(R.id.etBio);
        TextView tvEmail = view.findViewById(R.id.tvEmail);

        user = FirebaseAuth.getInstance().getCurrentUser();
        profile = FirebaseFirestore.getInstance().collection("users").document(user.getUid());
        tvEmail.setText(user.getEmail());

        // Load profile data from Firestore
        profile.get().addOnSuccessListener(doc -> {
            etName.setText(doc.getString("name"));
            etBio.setText(doc.getString("bio"));
            String url = doc.getString("photoUrl");
            if (url != null && !url.isEmpty()) showPhoto(url);
        }).addOnFailureListener(e -> toast("Could not load profile"));

        ivPhoto.setOnClickListener(v -> {
            Intent pick = new Intent(Intent.ACTION_GET_CONTENT);
            pick.setType("image/*");
            startActivityForResult(pick, 1);
        });

        view.findViewById(R.id.btnSave).setOnClickListener(v -> {
            String name = etName.getText().toString().trim();
            if (name.isEmpty()) {
                toast("Name is required");
                return;
            }
            Map<String, Object> data = new HashMap<>();
            data.put("name", name);
            data.put("bio", etBio.getText().toString().trim());

            progress.setVisibility(View.VISIBLE);
            profile.set(data, SetOptions.merge()).addOnCompleteListener(task -> {
                progress.setVisibility(View.GONE);
                toast(task.isSuccessful() ? "Profile saved" : "Save failed");
            });
            user.updateProfile(new UserProfileChangeRequest.Builder()
                    .setDisplayName(name).build());
        });

        view.findViewById(R.id.btnLogout).setOnClickListener(v -> {
            FirebaseAuth.getInstance().signOut();
            Intent intent = new Intent(getContext(), LoginActivity.class);
            intent.setFlags(Intent.FLAG_ACTIVITY_NEW_TASK | Intent.FLAG_ACTIVITY_CLEAR_TASK);
            startActivity(intent);
        });

        return view;
    }

    @Override
    public void onActivityResult(int requestCode, int resultCode, Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != 1 || resultCode != Activity.RESULT_OK || data == null) return;
        Uri image = data.getData();
        Context context = requireContext().getApplicationContext();

        progress.setVisibility(View.VISIBLE);
        new Thread(() -> {
            try {
                byte[] jpeg = shrinkImage(context, image);
                String url = uploadToCloudinary(jpeg);

                Map<String, Object> update = new HashMap<>();
                update.put("photoUrl", url);
                profile.set(update, SetOptions.merge())
                        .addOnSuccessListener(x -> {
                            progress.setVisibility(View.GONE);
                            showPhoto(url);
                            toast("Photo updated");
                        })
                        .addOnFailureListener(e -> {
                            progress.setVisibility(View.GONE);
                            toast("Save failed");
                        });
            } catch (Exception e) {
                runOnUi(() -> {
                    progress.setVisibility(View.GONE);
                    toast("Upload failed");
                });
            }
        }).start();
    }

    // Shrink the picked image to max ~800px and compress it as JPEG
    private byte[] shrinkImage(Context context, Uri uri) throws Exception {
        InputStream in = context.getContentResolver().openInputStream(uri);
        ByteArrayOutputStream raw = new ByteArrayOutputStream();
        byte[] buffer = new byte[8192];
        int n;
        while ((n = in.read(buffer)) != -1) raw.write(buffer, 0, n);
        in.close();
        byte[] bytes = raw.toByteArray();

        BitmapFactory.Options options = new BitmapFactory.Options();
        options.inJustDecodeBounds = true;
        BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);
        options.inSampleSize = Math.max(1, Math.max(options.outWidth, options.outHeight) / 800);
        options.inJustDecodeBounds = false;
        Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length, options);

        ByteArrayOutputStream out = new ByteArrayOutputStream();
        bitmap.compress(Bitmap.CompressFormat.JPEG, 85, out);
        return out.toByteArray();
    }

    // Upload the image to Cloudinary and return its public link
    private String uploadToCloudinary(byte[] jpeg) throws Exception {
        String boundary = "----MiniSocial" + System.currentTimeMillis();
        String lineEnd = "\r\n";

        URL url = new URL("https://api.cloudinary.com/v1_1/" + CLOUD_NAME + "/image/upload");
        HttpURLConnection connection = (HttpURLConnection) url.openConnection();
        connection.setDoOutput(true);
        connection.setRequestMethod("POST");
        connection.setRequestProperty("Content-Type", "multipart/form-data; boundary=" + boundary);

        DataOutputStream out = new DataOutputStream(connection.getOutputStream());
        out.writeBytes("--" + boundary + lineEnd);
        out.writeBytes("Content-Disposition: form-data; name=\"upload_preset\"" + lineEnd + lineEnd);
        out.writeBytes(UPLOAD_PRESET + lineEnd);
        out.writeBytes("--" + boundary + lineEnd);
        out.writeBytes("Content-Disposition: form-data; name=\"file\"; filename=\"photo.jpg\"" + lineEnd);
        out.writeBytes("Content-Type: image/jpeg" + lineEnd + lineEnd);
        out.write(jpeg);
        out.writeBytes(lineEnd + "--" + boundary + "--" + lineEnd);
        out.flush();
        out.close();

        int code = connection.getResponseCode();
        InputStream stream = code < 400 ? connection.getInputStream() : connection.getErrorStream();
        ByteArrayOutputStream response = new ByteArrayOutputStream();
        byte[] buffer = new byte[4096];
        int n;
        while ((n = stream.read(buffer)) != -1) response.write(buffer, 0, n);
        stream.close();

        if (code != 200) throw new Exception("Upload error " + code);
        return new JSONObject(response.toString("UTF-8")).getString("secure_url");
    }

    // Download the photo from its link and show it
    private void showPhoto(String link) {
        new Thread(() -> {
            try {
                InputStream in = new URL(link).openStream();
                ByteArrayOutputStream raw = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                int n;
                while ((n = in.read(buffer)) != -1) raw.write(buffer, 0, n);
                in.close();
                byte[] bytes = raw.toByteArray();
                Bitmap bitmap = BitmapFactory.decodeByteArray(bytes, 0, bytes.length);
                runOnUi(() -> ivPhoto.setImageBitmap(bitmap));
            } catch (Exception ignored) {
                runOnUi(() -> toast("Could not load photo"));
            }
        }).start();
    }

    private void runOnUi(Runnable action) {
        if (getActivity() != null) getActivity().runOnUiThread(action);
    }

    private void toast(String message) {
        if (getContext() != null) {
            Toast.makeText(getContext(), message, Toast.LENGTH_SHORT).show();
        }
    }
}