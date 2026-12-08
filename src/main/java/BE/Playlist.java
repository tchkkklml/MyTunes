package BE;

import java.util.ArrayList;
import java.util.List;

public class Playlist {

        private int id;
        private String name;
        private List<Song> songs = new ArrayList<>();

        public Playlist(int id, String name) {
            this.id = id;
            this.name = name;
        }

        public int getId() { return id; }
        public void setId(int id) { this.id = id; }
        public String getName() { return name; }
        public void setName(String name) { this.name = name; }
        public List<Song> getSongs() { return songs; }
        public int getSongCount() { return songs.size(); }
        @Override
        public String toString() { return name; }

        public int getTotalDuration() {
                int total = 0;
                for (Song song : songs) {
                        total += song.getDuration();
                }
                return total;
        }
    }




