package app.service;

import java.io.*;
import java.nio.file.*;
import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;
import java.util.zip.ZipOutputStream;

public class BackupService {
    private static final String DATA_DIR = "data";
    private static final String BACKUP_DIR = "backups";
    
    /**
     * Create a full system backup
     */
    public BackupResult createBackup(String backupName) {
        BackupResult result = new BackupResult();
        
        try {
            // Create backup directory if it doesn't exist
            Files.createDirectories(Paths.get(BACKUP_DIR));
            
            // Generate backup filename
            String timestamp = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            String filename = backupName != null && !backupName.trim().isEmpty() 
                ? backupName + "_" + timestamp + ".zip"
                : "backup_" + timestamp + ".zip";
            
            Path backupPath = Paths.get(BACKUP_DIR, filename);
            
            // Create zip file with all data
            try (FileOutputStream fos = new FileOutputStream(backupPath.toFile());
                 ZipOutputStream zos = new ZipOutputStream(fos)) {
                
                // Add data directory to zip
                addDirectoryToZip(zos, Paths.get(DATA_DIR), DATA_DIR);
                
                result.success = true;
                result.backupPath = backupPath.toString();
                result.message = "Backup created successfully: " + filename;
                result.backupSize = Files.size(backupPath);
                
            }
            
        } catch (Exception e) {
            result.success = false;
            result.message = "Backup failed: " + e.getMessage();
        }
        
        return result;
    }
    
    /**
     * Restore from backup
     */
    public RestoreResult restoreFromBackup(String backupFilePath) {
        RestoreResult result = new RestoreResult();
        
        try {
            Path backupPath = Paths.get(backupFilePath);
            
            if (!Files.exists(backupPath)) {
                result.success = false;
                result.message = "Backup file not found: " + backupFilePath;
                return result;
            }
            
            // Create backup of current data before restore
            String currentBackupName = "pre_restore_" + 
                LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd_HHmmss"));
            BackupResult currentBackup = createBackup(currentBackupName);
            
            // Clear current data directory
            if (Files.exists(Paths.get(DATA_DIR))) {
                deleteDirectoryRecursively(Paths.get(DATA_DIR));
            }
            
            // Extract backup
            try (FileInputStream fis = new FileInputStream(backupPath.toFile());
                 ZipInputStream zis = new ZipInputStream(fis)) {
                
                ZipEntry entry;
                while ((entry = zis.getNextEntry()) != null) {
                    Path extractPath = Paths.get(entry.getName());
                    
                    if (entry.isDirectory()) {
                        Files.createDirectories(extractPath);
                    } else {
                        // Create parent directories if they don't exist
                        Files.createDirectories(extractPath.getParent());
                        
                        // Extract file
                        try (FileOutputStream fos = new FileOutputStream(extractPath.toFile())) {
                            byte[] buffer = new byte[1024];
                            int length;
                            while ((length = zis.read(buffer)) > 0) {
                                fos.write(buffer, 0, length);
                            }
                        }
                    }
                    zis.closeEntry();
                }
                
                result.success = true;
                result.message = "Restore completed successfully. Previous data backed up as: " + 
                    (currentBackup.success ? currentBackup.backupPath : "backup failed");
                result.restoredFiles = countFilesInDirectory(Paths.get(DATA_DIR));
                
            }
            
        } catch (Exception e) {
            result.success = false;
            result.message = "Restore failed: " + e.getMessage();
        }
        
        return result;
    }
    
    /**
     * List available backups
     */
    public BackupInfo[] listBackups() {
        try {
            if (!Files.exists(Paths.get(BACKUP_DIR))) {
                return new BackupInfo[0];
            }
            
            return Files.list(Paths.get(BACKUP_DIR))
                    .filter(path -> path.toString().endsWith(".zip"))
                    .map(this::createBackupInfo)
                    .sorted((a, b) -> b.createdTime.compareTo(a.createdTime))
                    .toArray(BackupInfo[]::new);
                    
        } catch (Exception e) {
            return new BackupInfo[0];
        }
    }
    
    /**
     * Delete a backup file
     */
    public boolean deleteBackup(String backupPath) {
        try {
            return Files.deleteIfExists(Paths.get(backupPath));
        } catch (Exception e) {
            return false;
        }
    }
    
    /**
     * Verify backup integrity
     */
    public VerificationResult verifyBackup(String backupFilePath) {
        VerificationResult result = new VerificationResult();
        
        try {
            Path backupPath = Paths.get(backupFilePath);
            
            if (!Files.exists(backupPath)) {
                result.valid = false;
                result.message = "Backup file not found";
                return result;
            }
            
            // Check if it's a valid zip file
            try (ZipInputStream zis = new ZipInputStream(new FileInputStream(backupPath.toFile()))) {
                ZipEntry entry;
                int fileCount = 0;
                boolean hasDataDir = false;
                
                while ((entry = zis.getNextEntry()) != null) {
                    fileCount++;
                    if (entry.getName().startsWith(DATA_DIR)) {
                        hasDataDir = true;
                    }
                    zis.closeEntry();
                }
                
                result.valid = hasDataDir && fileCount > 0;
                result.message = hasDataDir 
                    ? "Valid backup with " + fileCount + " entries"
                    : "Invalid backup: missing data directory";
                result.fileCount = fileCount;
                
            }
            
        } catch (Exception e) {
            result.valid = false;
            result.message = "Backup verification failed: " + e.getMessage();
        }
        
        return result;
    }
    
    // Helper methods
    private void addDirectoryToZip(ZipOutputStream zos, Path dirPath, String zipPath) throws IOException {
        if (!Files.exists(dirPath)) {
            return;
        }
        
        Files.walk(dirPath)
                .filter(path -> !Files.isDirectory(path))
                .forEach(path -> {
                    try {
                        String relativePath = zipPath + "/" + dirPath.relativize(path).toString().replace("\\", "/");
                        ZipEntry entry = new ZipEntry(relativePath);
                        zos.putNextEntry(entry);
                        
                        Files.copy(path, zos);
                        zos.closeEntry();
                    } catch (IOException e) {
                        throw new RuntimeException(e);
                    }
                });
    }
    
    private void deleteDirectoryRecursively(Path path) throws IOException {
        if (Files.exists(path)) {
            Files.walk(path)
                    .sorted((a, b) -> b.compareTo(a)) // Delete files before directories
                    .forEach(p -> {
                        try {
                            Files.delete(p);
                        } catch (IOException e) {
                            // Ignore deletion errors
                        }
                    });
        }
    }
    
    private int countFilesInDirectory(Path path) {
        try {
            if (!Files.exists(path)) return 0;
            
            return (int) Files.walk(path)
                    .filter(Files::isRegularFile)
                    .count();
        } catch (Exception e) {
            return 0;
        }
    }
    
    private BackupInfo createBackupInfo(Path path) {
        BackupInfo info = new BackupInfo();
        info.filename = path.getFileName().toString();
        info.fullPath = path.toString();
        
        try {
            info.size = Files.size(path);
            info.createdTime = Files.getLastModifiedTime(path).toString();
        } catch (Exception e) {
            info.size = 0;
            info.createdTime = "Unknown";
        }
        
        return info;
    }
    
    // Result classes
    public static class BackupResult {
        public boolean success;
        public String message;
        public String backupPath;
        public long backupSize;
    }
    
    public static class RestoreResult {
        public boolean success;
        public String message;
        public int restoredFiles;
    }
    
    public static class BackupInfo {
        public String filename;
        public String fullPath;
        public long size;
        public String createdTime;
        
        public String getFormattedSize() {
            if (size < 1024) return size + " B";
            if (size < 1024 * 1024) return (size / 1024) + " KB";
            return (size / (1024 * 1024)) + " MB";
        }
    }
    
    public static class VerificationResult {
        public boolean valid;
        public String message;
        public int fileCount;
    }
}