package Evelyn.client.core;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.channels.SeekableByteChannel;
import java.nio.file.AtomicMoveNotSupportedException;
import java.nio.file.FileAlreadyExistsException;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.LinkOption;
import java.nio.file.NoSuchFileException;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.StandardCopyOption;
import java.nio.file.StandardOpenOption;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.Set;

public final class EvelynConfigDirectory {
   public static final String DIRECTORY_NAME = "Evelyncfg";
   public static final String IMPORT_MARKER = ".evelyn-import-v1";
   private static final int MAX_DEPTH = 16;
   private static final int MAX_ENTRIES = 10000;
   private static final long MAX_FILE_BYTES = 16777216L;
   private static final long MAX_TOTAL_BYTES = 134217728L;
   private static volatile EvelynConfigDirectory.ImportReport lastReport;

   private EvelynConfigDirectory() {
   }

   public static EvelynConfigDirectory.ImportReport lastImportReport() {
      return lastReport;
   }

   public static synchronized Path resolve(Path gameDirectory) throws IOException {
      Path root = gameDirectory.toAbsolutePath().normalize().toRealPath();
      Path target = root.resolve("Evelyncfg");
      checkedDirectory(root, target);
      EvelynConfigDirectory.ImportState importState = new EvelynConfigDirectory.ImportState(root);
      importTree(root.resolve("flower"), target, importState);
      importTree(root.resolve("setsuna"), target.resolve("visual"), importState);
      importTree(root.resolve(".setsuna"), target.resolve("visual"), importState);
      lastReport = new EvelynConfigDirectory.ImportReport(importState.copied, importState.preserved, importState.skippedLinks, importState.failures);
      if (importState.failures == 0) {
         writeMarker(root, target);
      }
      return target;
   }

   private static void importTree(final Path path3, final Path path2, final EvelynConfigDirectory.ImportState importState) {
      try {
         try {
            Files.readAttributes(path3, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
         } catch (NoSuchFileException error) {
            return;
         }

         if (!plainDirectory(importState.root, path3)) {
            importState.skippedLinks++;
            return;
         }

         checkedDirectory(importState.root, path2);
         Files.walkFileTree(path3, Set.of(), 16, new SimpleFileVisitor<Path>() {
            public FileVisitResult preVisitDirectory(Path directory, BasicFileAttributes attributes) {
               if (!importState.visit()) {
                  return FileVisitResult.TERMINATE;
               }

               try {
                  if (!EvelynConfigDirectory.plainDirectory(importState.root, directory)) {
                     importState.skippedLinks++;
                     return FileVisitResult.SKIP_SUBTREE;
                  }

                  EvelynConfigDirectory.checkedDirectory(importState.root, this.target(directory));
               } catch (IOException | SecurityException error) {
                  importState.failures++;
                  return FileVisitResult.SKIP_SUBTREE;
               }

               return FileVisitResult.CONTINUE;
            }

            public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
               if (!importState.visit()) {
                  return FileVisitResult.TERMINATE;
               }

               try {
                  if (attributes.isSymbolicLink() || !file.toRealPath().equals(file.toAbsolutePath().normalize())) {
                     importState.skippedLinks++;
                  } else if (attributes.isDirectory()) {
                     importState.failures++;
                  } else if (attributes.isRegularFile()) {
                     EvelynConfigDirectory.copyMissing(file, this.target(file), attributes.size(), importState);
                  }
               } catch (IOException | SecurityException error) {
                  importState.failures++;
               }

               return FileVisitResult.CONTINUE;
            }

            public FileVisitResult visitFileFailed(Path file, IOException error) {
               importState.failures++;
               return importState.visit() ? FileVisitResult.CONTINUE : FileVisitResult.TERMINATE;
            }

            public FileVisitResult postVisitDirectory(Path directory, IOException error) {
               if (error != null) {
                  importState.failures++;
               }

               return FileVisitResult.CONTINUE;
            }

            private Path target(Path sourcePath) throws IOException {
               Path resolvedPath = path2.resolve(path3.relativize(sourcePath)).normalize();
               if (!resolvedPath.startsWith(path2)) {
                  throw new IOException("Invalid legacy configuration path");
               } else {
                  return resolvedPath;
               }
            }
         });
      } catch (IOException | SecurityException error2) {
         importState.failures++;
      }
   }

   private static void copyMissing(Path source, Path target, long size, EvelynConfigDirectory.ImportState importState) throws IOException {
      checkedDirectory(importState.root, target.getParent());
      if (Files.exists(target, LinkOption.NOFOLLOW_LINKS)) {
         if (!plainRegularFile(importState.root, target)) {
            throw new IOException("Existing configuration target is not a plain file");
         }
         importState.preserved++;
         return;
      }

      if (size < 0L || size > MAX_FILE_BYTES || size > MAX_TOTAL_BYTES - importState.bytes) {
         throw new IOException("Legacy configuration import size limit exceeded");
      }

      Path temp = Files.createTempFile(target.getParent(), ".evelyn-import-", ".tmp");
      try {
         long copied = 0L;
         try (SeekableByteChannel input = Files.newByteChannel(source, Set.of(StandardOpenOption.READ, LinkOption.NOFOLLOW_LINKS));
              SeekableByteChannel output = Files.newByteChannel(temp, Set.of(StandardOpenOption.WRITE, LinkOption.NOFOLLOW_LINKS))) {
            ByteBuffer buffer = ByteBuffer.allocate(8192);
            while (input.read(buffer) != -1) {
               buffer.flip();
               copied += buffer.remaining();
               if (copied > MAX_FILE_BYTES || copied > MAX_TOTAL_BYTES - importState.bytes) {
                  throw new IOException("Legacy configuration grew beyond the import size limit");
               }
               while (buffer.hasRemaining()) {
                  output.write(buffer);
               }
               buffer.clear();
            }
         }

         importState.bytes += copied;
         checkedDirectory(importState.root, target.getParent());
         try {
            Files.move(temp, target);
            importState.copied++;
         } catch (FileAlreadyExistsException error) {
            if (!plainRegularFile(importState.root, target)) {
               throw error;
            }
            importState.preserved++;
         }
      } finally {
         Files.deleteIfExists(temp);
      }
   }

   private static void checkedDirectory(Path root, Path directory) throws IOException {
      Path normalized = directory.toAbsolutePath().normalize();
      if (!normalized.startsWith(root)) {
         throw new IOException("Configuration path is outside the game directory");
      }

      Path current = root;
      for (Path part : root.relativize(normalized)) {
         current = current.resolve(part);
         if (!Files.exists(current, LinkOption.NOFOLLOW_LINKS)) {
            try {
               Files.createDirectory(current);
            } catch (FileAlreadyExistsException ignored) {
            }
         }
         if (!plainDirectory(root, current)) {
            throw new IOException("Configuration directory contains a link or non-directory component");
         }
      }
   }

   private static boolean plainDirectory(Path path, Path path2) throws IOException {
      BasicFileAttributes basicFileAttributes = Files.readAttributes(path2, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
      return basicFileAttributes.isDirectory() && !basicFileAttributes.isSymbolicLink() && path2.startsWith(path) && path2.toRealPath().equals(path2.toAbsolutePath().normalize());
   }

   private static boolean plainRegularFile(Path path, Path path2) throws IOException {
      BasicFileAttributes basicFileAttributes = Files.readAttributes(path2, BasicFileAttributes.class, LinkOption.NOFOLLOW_LINKS);
      return basicFileAttributes.isRegularFile() && !basicFileAttributes.isSymbolicLink() && path2.startsWith(path) && path2.toRealPath().equals(path2.toAbsolutePath().normalize());
   }

   private static void writeMarker(Path path2, Path path) throws IOException {
      checkedDirectory(path2, path);
      Path path3 = path.resolve(".evelyn-import-v1");
      if (Files.exists(path3, LinkOption.NOFOLLOW_LINKS)) {
         if (!plainRegularFile(path2, path3)) {
            throw new IOException("Configuration import marker is not a plain file");
         }
      } else {
         Path path4 = Files.createTempFile(path, ".evelyn-marker-", ".tmp");

         try {
            Files.writeString(path4, "v1\nCopied missing Flower and Setsuna configuration; existing Evelyn files retained.\n");
            checkedDirectory(path2, path);

            try {
               Files.move(path4, path3, StandardCopyOption.ATOMIC_MOVE);
            } catch (AtomicMoveNotSupportedException error) {
            }
         } finally {
            Files.deleteIfExists(path4);
         }
      }
   }



   
   public record ImportReport(int copied, int preserved, int skippedLinks, int failures) {
   }

   private static final class ImportState {
      private final Path root;
      private int visited;
      private int copied;
      private int preserved;
      private int skippedLinks;
      private int failures;
      private long bytes;

      private ImportState(Path path) {
         this.root = path;
      }

      private boolean visit() {
         if (++this.visited > 10000) {
            this.failures++;
            return false;
         } else {
            return true;
         }
      }
   }
   static {
      lastReport = new EvelynConfigDirectory.ImportReport(0, 0, 0, 0);
   }
}
