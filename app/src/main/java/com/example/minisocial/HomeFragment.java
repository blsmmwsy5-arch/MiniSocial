package com.example.minisocial;

import android.os.Bundle;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.TextView;
import android.widget.Toast;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;
import com.google.firebase.firestore.DocumentSnapshot;
import com.google.firebase.firestore.FirebaseFirestore;
import com.google.firebase.firestore.ListenerRegistration;
import com.google.firebase.firestore.Query;
import java.util.ArrayList;
import java.util.List;

public class HomeFragment extends Fragment {

    private final List<DocumentSnapshot> posts = new ArrayList<>();
    private ListenerRegistration listener;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        RecyclerView list = new RecyclerView(requireContext());
        list.setLayoutManager(new LinearLayoutManager(getContext()));

        RecyclerView.Adapter<RecyclerView.ViewHolder> adapter =
                new RecyclerView.Adapter<RecyclerView.ViewHolder>() {
            @Override
            public RecyclerView.ViewHolder onCreateViewHolder(ViewGroup parent, int type) {
                View item = LayoutInflater.from(parent.getContext())
                        .inflate(R.layout.item_post, parent, false);
                return new RecyclerView.ViewHolder(item) {};
            }

            @Override
            public void onBindViewHolder(RecyclerView.ViewHolder holder, int position) {
                DocumentSnapshot post = posts.get(position);
                TextView author = holder.itemView.findViewById(R.id.tvAuthor);
                TextView text = holder.itemView.findViewById(R.id.tvText);
                author.setText(post.getString("authorName"));
                text.setText(post.getString("text"));
            }

            @Override
            public int getItemCount() {
                return posts.size();
            }
        };
        list.setAdapter(adapter);

        listener = FirebaseFirestore.getInstance().collection("posts")
                .orderBy("timestamp", Query.Direction.DESCENDING)
                .addSnapshotListener((value, error) -> {
                    if (error != null || value == null) {
                        Toast.makeText(getContext(), "Could not load posts",
                                Toast.LENGTH_SHORT).show();
                        return;
                    }
                    posts.clear();
                    posts.addAll(value.getDocuments());
                    adapter.notifyDataSetChanged();
                });

        return list;
    }

    @Override
    public void onDestroyView() {
        super.onDestroyView();
        if (listener != null) listener.remove();
    }
}