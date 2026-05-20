package com.example.pokemonexplorer;

import android.content.Context;
import android.os.AsyncTask;
import android.os.Bundle;
import android.view.View;
import android.view.inputmethod.InputMethodManager;
import android.widget.EditText;
import android.widget.ListView;

import androidx.appcompat.app.AppCompatActivity;

import com.google.android.material.floatingactionbutton.FloatingActionButton;
import com.google.android.material.snackbar.Snackbar;

import org.json.JSONArray;
import org.json.JSONObject;

import java.io.BufferedReader;
import java.io.InputStreamReader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;

public class MainActivity extends AppCompatActivity {

    private View root;
    private EditText typeInput;
    private ListView listView;
    private FloatingActionButton fab;

    private ArrayList<Pokemon> data = new ArrayList<>();
    private PokemonArrayAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_main);

        root = findViewById(R.id.root);
        typeInput = findViewById(R.id.typeInput);
        listView = findViewById(R.id.listView);
        fab = findViewById(R.id.fab);

        adapter = new PokemonArrayAdapter(this, data);
        listView.setAdapter(adapter);

        fab.setOnClickListener(v -> {
            hideKeyboard();

            String type = typeInput.getText().toString().trim().toLowerCase();
            if (type.isEmpty()) {
                Snackbar.make(root, "Please enter a Pokémon type", Snackbar.LENGTH_LONG).show();
                return;
            }

            new FetchPokemonByTypeTask().execute(type);
        });
    }

    private void hideKeyboard() {
        View view = this.getCurrentFocus();
        if (view != null) {
            InputMethodManager imm = (InputMethodManager) getSystemService(Context.INPUT_METHOD_SERVICE);
            imm.hideSoftInputFromWindow(view.getWindowToken(), 0);
        }
    }

    private class FetchPokemonByTypeTask extends AsyncTask<String, Void, ArrayList<Pokemon>> {

        private String errorMsg = null;

        @Override
        protected void onPreExecute() {
            fab.setEnabled(false);
        }

        @Override
        protected ArrayList<Pokemon> doInBackground(String... strings) {
            String type = strings[0];

            try {
                // 1) Fetch the type endpoint
                String typeUrl = "https://pokeapi.co/api/v2/type/" + type + "/";
                String typeJson = httpGet(typeUrl);
                JSONObject typeObj = new JSONObject(typeJson);

                // 2) Get pokemon list from that type
                JSONArray pokemonArray = typeObj.getJSONArray("pokemon");

                ArrayList<Pokemon> results = new ArrayList<>();
                int limit = Math.min(20, pokemonArray.length());

                for (int i = 0; i < limit; i++) {
                    JSONObject entry = pokemonArray.getJSONObject(i);
                    JSONObject pObj = entry.getJSONObject("pokemon");

                    String name = pObj.getString("name");
                    String url = pObj.getString("url");

                    // 3) Fetch each pokemon detail
                    String detailJson = httpGet(url);
                    JSONObject detailObj = new JSONObject(detailJson);

                    // image
                    String imageUrl = "";
                    if (detailObj.has("sprites")) {
                        JSONObject sprites = detailObj.getJSONObject("sprites");
                        imageUrl = sprites.optString("front_default", "");
                    }

                    // stats
                    int hp = 0, attack = 0, defense = 0, spAtk = 0, spDef = 0, speed = 0;

                    JSONArray statsArr = detailObj.getJSONArray("stats");
                    for (int s = 0; s < statsArr.length(); s++) {
                        JSONObject statEntry = statsArr.getJSONObject(s);
                        int base = statEntry.getInt("base_stat");
                        String statName = statEntry.getJSONObject("stat").getString("name");

                        switch (statName) {
                            case "hp": hp = base; break;
                            case "attack": attack = base; break;
                            case "defense": defense = base; break;
                            case "special-attack": spAtk = base; break;
                            case "special-defense": spDef = base; break;
                            case "speed": speed = base; break;
                        }
                    }

                    results.add(new Pokemon(name, imageUrl, hp, attack, defense, spAtk, spDef, speed));
                }

                return results;

            } catch (Exception e) {
                errorMsg = e.getMessage();
                return null;
            }
        }

        @Override
        protected void onPostExecute(ArrayList<Pokemon> results) {
            fab.setEnabled(true);

            if (results == null) {
                String msg = (errorMsg == null) ? "Unknown error" : ("Error: " + errorMsg);
                Snackbar.make(root, msg, Snackbar.LENGTH_LONG).show();
                return;
            }

            data.clear();
            data.addAll(results);
            adapter.notifyDataSetChanged();
        }

        private String httpGet(String urlStr) throws Exception {
            URL url = new URL(urlStr);
            HttpURLConnection conn = (HttpURLConnection) url.openConnection();
            conn.setRequestMethod("GET");
            conn.setConnectTimeout(15000);
            conn.setReadTimeout(15000);

            int code = conn.getResponseCode();
            if (code < 200 || code >= 300) {
                throw new RuntimeException(code + ", " + conn.getResponseMessage());
            }

            BufferedReader br = new BufferedReader(new InputStreamReader(conn.getInputStream()));
            StringBuilder sb = new StringBuilder();
            String line;
            while ((line = br.readLine()) != null) sb.append(line);
            br.close();
            conn.disconnect();

            return sb.toString();
        }
    }
}