package com.example.minisocial;

import android.graphics.Color;
import android.os.Bundle;
import android.view.Gravity;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.auth.FirebaseAuth;
import com.google.firebase.auth.FirebaseUser;
import com.google.firebase.database.ChildEventListener;
import com.google.firebase.database.DataSnapshot;
import com.google.firebase.database.DatabaseError;
import com.google.firebase.database.DatabaseReference;
import com.google.firebase.database.FirebaseDatabase;
import com.google.firebase.database.ServerValue;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class ChatFragment extends Fragment {

    private DatabaseReference chat;
    private ChildEventListener listener;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        View view = inflater.inflate(R.layout.fragment_chat, container, false);
        RecyclerView list = view.findViewById(R.id.rvMessages);
        EditText etMessage = view.findViewById(R.id.etMessage);
        FirebaseUser user = FirebaseAuth.getInstance().getCurrentUser();
        List<DataSnapshot> messages = new ArrayList<>();

        LinearLayoutManager manager = new LinearLayoutManager(getContext());
        manager.setStackFromEnd(true);
        list.setLayoutManager(manager);

        RecyclerView.Adapter<RecyclerView.ViewHolder> adapter =
                new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
                LinearLayout row = new LinearLayout(parent.getContext());
                row.setLayoutParams(new RecyclerView.LayoutParams(-1, -2));
                TextView bubble = new TextView(parent.getContext());
                bubble.setPadding(32, 20, 32, 20);
                bubble.setTextColor(Color.BLACK);
                LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(-2, -2);
                params.setMargins(8, 8, 8, 8);
                row.addView(bubble, params);
                return new RecyclerView.ViewHolder(row) {};
            }

            @Override
            public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
                DataSnapshot message = messages.get(position);
                LinearLayout row = (LinearLayout) holder.itemView;
                TextView bubble = (TextView) row.getChildAt(0);
                String senderId = message.child("senderId").getValue(String.class);
                String name = message.child("senderName").getValue(String.class);
                String text = message.child("text").getValue(String.class);
                boolean mine = user.getUid().equals(senderId);

                row.setGravity(mine ? Gravity.END : Gravity.START);
                bubble.setBackgroundColor(Color.parseColor(mine ? "#C8E6C9" : "#E0E0E0"));
                bubble.setText(mine ? text : name + "\n" + text);
            }

            @Override
            public int getItemCount() {
                return messages.size();
            }
        };
        list.setAdapter(adapter);

        chat = FirebaseDatabase.getInstance().getReference("messages");
        listener = new ChildEventListener() {
            @Override
            public void onChildAdded(DataSnapshot snapshot, String previous) {
                messages.add(snapshot);
                adapter.notifyItemInserted(messages.size() - 1);
                list.scrollToPosition(messages.size() - 1);
            }

            @Override
            public void onChildChanged(DataSnapshot snapshot, String previous) {}

            @Override
            public void onChildRemoved(DataSnapshot snapshot) {}

            @Override
            public void onChildMoved(DataSnapshot snapshot, String previous) {}

            @Override
            public void onCancelled(DatabaseError error) {
                Toast.makeText(getContext(), "Could not load chat", Toast.LENGTH_SHORT).show();
            }
        };
        chat.addChildEventListener(listener);

        view.findViewById(R.id.btnSend).setOnClickListener(v -> {
            String text = etMessage.getText().toString().trim();
            if (text.isEmpty()) return;

            Map<String, Object> message = new HashMap<>();
            message.put("senderId", user.getUid());
            message.put("senderName", user.getDisplayName());
            message.put("text", text);
            message.put("timestamp", ServerValue.TIMESTAMP);

            chat.push().setValue(message).addOnFailureListener(e ->
                    Toast.makeText(v.getContext(), "Message not sent",
                            Toast.LENGTH_SHORT).show());
            etMessage.setText("");
        });

        return view;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        chat.removeEventListener(listener);
    }
}