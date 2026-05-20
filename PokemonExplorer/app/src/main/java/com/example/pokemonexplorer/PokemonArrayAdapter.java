package com.example.pokemonexplorer;

import android.content.Context;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.AsyncTask;
import android.util.LruCache;
import android.view.LayoutInflater;
import android.view.View;
import android.view.ViewGroup;
import android.widget.ArrayAdapter;
import android.widget.ImageView;
import android.widget.TextView;

import java.io.InputStream;
import java.net.HttpURLConnection;
import java.net.URL;
import java.util.ArrayList;

public class PokemonArrayAdapter extends ArrayAdapter<Pokemon> {

    private final LayoutInflater inflater;

    // Simple bitmap cache (required-ish by your instructions)
    private static LruCache<String, Bitmap> bitmapCache;

    public PokemonArrayAdapter(Context context, ArrayList<Pokemon> data) {
        super(context, 0, data);
        inflater = LayoutInflater.from(context);

        if (bitmapCache == null) {
            int maxKb = (int) (Runtime.getRuntime().maxMemory() / 1024);
            int cacheKb = maxKb / 8;
            bitmapCache = new LruCache<String, Bitmap>(cacheKb) {
                @Override
                protected int sizeOf(String key, Bitmap value) {
                    return value.getByteCount() / 1024;
                }
            };
        }
    }

    static class ViewHolder {
        ImageView img;
        TextView name;
        TextView hp, atk, def, spAtk, spDef, speed;
    }

    @Override
    public View getView(int position, View convertView, ViewGroup parent) {
        ViewHolder h;

        if (convertView == null) {
            convertView = inflater.inflate(R.layout.list_item_pokemon, parent, false);
            h = new ViewHolder();
            h.img = convertView.findViewById(R.id.pokemonImage);
            h.name = convertView.findViewById(R.id.nameText);
            h.hp = convertView.findViewById(R.id.hpText);
            h.atk = convertView.findViewById(R.id.attackText);
            h.def = convertView.findViewById(R.id.defenseText);
            h.spAtk = convertView.findViewById(R.id.spAtkText);
            h.spDef = convertView.findViewById(R.id.spDefText);
            h.speed = convertView.findViewById(R.id.speedText);

            convertView.setTag(h);
        } else {
            h = (ViewHolder) convertView.getTag();
        }

        Pokemon p = getItem(position);
        if (p == null) return convertView;

        h.name.setText(p.getName());
        h.hp.setText("HP: " + p.getHp());
        h.atk.setText("Attack: " + p.getAttack());
        h.def.setText("Defense: " + p.getDefense());
        h.spAtk.setText("Sp. Atk: " + p.getSpecialAttack());
        h.spDef.setText("Sp. Def: " + p.getSpecialDefense());
        h.speed.setText("Speed: " + p.getSpeed());

        // Image loading with cache
        String url = p.getImageUrl();
        h.img.setImageResource(android.R.drawable.ic_menu_report_image); // placeholder

        if (url != null && !url.isEmpty()) {
            Bitmap cached = bitmapCache.get(url);
            if (cached != null) {
                h.img.setImageBitmap(cached);
            } else {
                // Tag the ImageView so async won't mismatch images when scrolling
                h.img.setTag(url);
                new ImageTask(h.img).execute(url);
            }
        }

        return convertView;
    }

    private class ImageTask extends AsyncTask<String, Void, Bitmap> {
        private final ImageView target;
        private String url;

        ImageTask(ImageView target) {
            this.target = target;
        }

        @Override
        protected Bitmap doInBackground(String... strings) {
            url = strings[0];

            try {
                URL u = new URL(url);
                HttpURLConnection conn = (HttpURLConnection) u.openConnection();
                conn.setConnectTimeout(15000);
                conn.setReadTimeout(15000);
                conn.connect();

                InputStream in = conn.getInputStream();
                Bitmap bmp = BitmapFactory.decodeStream(in);
                in.close();
                conn.disconnect();

                if (bmp != null) bitmapCache.put(url, bmp);
                return bmp;

            } catch (Exception e) {
                return null;
            }
        }

        @Override
        protected void onPostExecute(Bitmap bmp) {
            if (bmp == null) return;

            Object tag = target.getTag();
            if (tag != null && tag.equals(url)) {
                target.setImageBitmap(bmp);
            }
        }
    }
}