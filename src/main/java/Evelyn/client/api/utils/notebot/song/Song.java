package Evelyn.client.api.utils.notebot.song;

import java.util.ArrayList;
import java.util.Collections;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public class Song {
   private final Map<Integer, List<Note>> notesMap;
   private final String title;
   private int lastTick;
   private final Set<Note> requirements = new HashSet<>();
   private boolean finishedLoading = false;

   public Song(Map<Integer, List<Note>> notesMap, String title) {
      this.notesMap = notesMap;
      this.title = title;
   }

   public void put(int tick, Note note) {
      this.notesMap.computeIfAbsent(tick, ignored -> new ArrayList<>()).add(note);
   }

   public List<Note> get(int tick) {
      return this.notesMap.getOrDefault(tick, Collections.emptyList());
   }

   public void finishLoading() {
      if (this.finishedLoading) {
         throw new IllegalStateException("Song has already finished loading!");
      }

      this.lastTick = this.notesMap.isEmpty() ? 0 : Collections.max(this.notesMap.keySet());
      for (List<Note> notes : this.notesMap.values()) {
         this.requirements.addAll(notes);
      }
      this.finishedLoading = true;
   }

   public Set<Note> getRequirements() {
      if (!this.finishedLoading) {
         throw new IllegalStateException("Song is still loading!");
      }
      return this.requirements;
   }

   public int getLastTick() {
      if (!this.finishedLoading) {
         throw new IllegalStateException("Song is still loading!");
      }
      return this.lastTick;
   }

   public String getTitle() {
      return this.title;
   }
}
