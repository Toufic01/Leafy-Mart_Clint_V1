package com.example.leafymart_client_v1.Fragments;

import android.os.Bundle;
import android.util.Log;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.Toast;

import androidx.annotation.NonNull;
import androidx.annotation.Nullable;
import androidx.fragment.app.Fragment;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import com.android.volley.Request;
import com.android.volley.toolbox.JsonArrayRequest;
import com.example.leafymart_client_v1.Adapter.PlantAdapter;
import com.example.leafymart_client_v1.Model.PlantModel;
import com.example.leafymart_client_v1.R;
import com.example.leafymart_client_v1.Structure.ApiConfig;
import com.example.leafymart_client_v1.Structure.MySingleton;


import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

public class View_Tranding extends Fragment {

    private PlantAdapter plantAdapter;
    private final List<PlantModel> plants = new ArrayList<>();
    private RecyclerView recyclerView;

    @Override
    public View onCreateView(LayoutInflater inflater, ViewGroup container,
                             Bundle savedInstanceState) {
        return inflater.inflate(R.layout.fragment_view__tranding, container, false);
    }

    @Override
    public void onViewCreated(@NonNull View view, @Nullable Bundle savedInstanceState) {
        super.onViewCreated(view, savedInstanceState);

        // Initialize RecyclerView
        recyclerView = view.findViewById(R.id.all_products_recyclerView);
        recyclerView.setLayoutManager(new GridLayoutManager(requireContext(), 2));

        // Initialize adapter with empty list
        plantAdapter = new PlantAdapter(requireContext(), plants, PlantAdapter.VIEW_TYPE_TRENDING);
        recyclerView.setAdapter(plantAdapter);

        // Fetch products
        fetchAllProducts();
    }

    private void fetchAllProducts() {
        String url = ApiConfig.BASE_URL + "/products";

        JsonArrayRequest request = new JsonArrayRequest(Request.Method.GET, url, null,
                response -> {
                    plants.clear();
                    parseJsonArray(response);
                    plantAdapter.notifyDataSetChanged();

                    // Check if data was loaded
                    if (plants.isEmpty()) {
                        Toast.makeText(getContext(), "No products found", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(getContext(), "Loaded " + plants.size() + " products", Toast.LENGTH_SHORT).show();
                    }
                },
                error -> {
                    Toast.makeText(getContext(), "Error loading products: " + error.getMessage(), Toast.LENGTH_SHORT).show();
                    error.printStackTrace();
                });

        MySingleton.get(requireContext()).add(request);
    }

    private void parseJsonArray(JSONArray array) {
        try {
            for (int i = 0; i < array.length(); i++) {
                JSONObject obj = array.getJSONObject(i);

                // Debug: Log the entire JSON object
                Log.d("View_Tranding", "Product JSON: " + obj.toString());

                String imageUrl = obj.optString("image_url");

                // Handle image URL
                if (imageUrl == null || imageUrl.trim().isEmpty() || imageUrl.equalsIgnoreCase("null")) {
                    imageUrl = null;
                } else if (!imageUrl.startsWith("http")) {
                    imageUrl = ApiConfig.BASE_URL + "/" + imageUrl;
                }

                // Extract available field - handle both double and int values
                double available = 0;
                try {
                    if (obj.has("available")) {
                        available = obj.getDouble("available");
                    } else if (obj.has("total_item")) {
                        available = obj.getDouble("total_item");
                    }
                } catch (Exception e) {
                    Log.e("View_Tranding", "Error parsing available field: " + e.getMessage());
                }

                PlantModel plant = new PlantModel(
                        obj.getInt("id"),
                        obj.getString("name"),
                        obj.getDouble("price"),
                        obj.optString("category", ""),
                        imageUrl,
                        obj.optString("description", ""),
                        available, // Use the extracted available value
                        obj.optInt("people_rates", 0),
                        obj.optInt("sold", 0)
                );

                // Debug: Log the plant details
                Log.d("View_Tranding", plant.debugStockInfo());

                plants.add(plant);
            }
        } catch (Exception e) {
            e.printStackTrace();
            Toast.makeText(getContext(), "Error parsing products: " + e.getMessage(), Toast.LENGTH_SHORT).show();
        }
    }
}