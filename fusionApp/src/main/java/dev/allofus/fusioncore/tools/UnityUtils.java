package dev.allofus.fusioncore.tools;

import android.util.Log;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.io.RandomAccessFile;
import java.util.HashMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// https://github.com/BepInEx/BepInEx/blob/3fab71a1914132a1ce3a545caf3192da603f2258/Runtimes/Unity/BepInEx.Unity.Common/UnityInfo.cs#L61
public class UnityUtils {

    private static final String TAG = "UnityUtils";
    private static final int MAX_VERSION_LENGTH = 32;
    private static final Pattern UNITY_VERSION_PATTERN = Pattern.compile("^\\d+\\.\\d+\\.\\d+(?:[abcfp]\\d+|rc\\d+)?$");

    // Unity China builds append "c<N>" after the release number (TABS Pocket Edition: 2022.3.62f3c1), and some
    // sources append a revision hash. Keep only the leading "major.minor.patch<type><number>" token.
    private static final Pattern UNITY_VERSION_PREFIX = Pattern.compile("^(\\d+\\.\\d+\\.\\d+[abfp]\\d+)");

    private static final HashMap<String, int[]> lookupMap = new HashMap<>() {{
        put("globalgamemanagers", new int[]{0x14, 0x30});
        put("data.unity3d", new int[]{0x12});
        put("mainData", new int[]{0x14});
    }};

    public static String TryGetVersion(File dataFolder) {

        for (String fileName : lookupMap.keySet()) {
            if (!new File(dataFolder, fileName).exists()) {
                continue;
            }

            int[] offsets = lookupMap.get(fileName);
            if (offsets == null) {
                return null;
            }

            File file = new File(dataFolder, fileName);
            if (!file.exists() || !file.isFile()) {
                return null;
            }

            try (RandomAccessFile reader = new RandomAccessFile(file, "r")) {
                long length = reader.length();
                for (int offset : offsets) {
                    if (offset < 0 || offset >= length) {
                        continue;
                    }

                    reader.seek(offset);
                    String raw = readAsciiString(reader, MAX_VERSION_LENGTH);
                    String candidate = normalizeVersion(raw);
                    if (isValidUnityVersion(candidate)) {
                        Log.i(TAG, "Unity version read from " + fileName + " at 0x" + Integer.toHexString(offset)
                                + ": " + raw + " -> " + candidate);
                        return candidate;
                    }
                    Log.w(TAG, "Rejected Unity version candidate from " + fileName + " at 0x"
                            + Integer.toHexString(offset) + ": " + raw);
                }
            } catch (IOException ignored) {
                return null;
            }
        }

        return null;
    }

    public static boolean IsMetadataObfuscated(File metadata) {
        if (!metadata.exists())  { //very rare scenario.
            return true;
        }

        try (FileInputStream in = new FileInputStream(metadata)) {
            byte[] header = new byte[4];
            int bytesRead = in.read(header);
            if (bytesRead < 4) {
                return true;
            }

            boolean matchesMagic = (header[0] & 0xFF) == 0xAF &&
                                   (header[1] & 0xFF) == 0x1B &&
                                   (header[2] & 0xFF) == 0xB1 &&
                                   (header[3] & 0xFF) == 0xFA;

            return !matchesMagic;
        } catch (IOException e) {
            return false;
        }
    }
    private static String readAsciiString(RandomAccessFile reader, int maxLength) throws IOException {
        StringBuilder builder = new StringBuilder(maxLength);

        for (int i = 0; i < maxLength; i++) {
            int b = reader.read();
            if (b == -1 || b == 0) {
                break;
            }

            // Unity version tokens are plain ASCII; stop if binary content starts.
            if (b < 0x20 || b > 0x7E) {
                break;
            }

            builder.append((char) b);
        }

        if (builder.length() == 0) {
            return null;
        }

        return builder.toString().trim();
    }

    private static String normalizeVersion(String value) {
        if (value == null || isValidUnityVersion(value)) {
            return value;
        }
        Matcher match = UNITY_VERSION_PREFIX.matcher(value);
        return match.find() ? match.group(1) : value;
    }

    private static boolean isValidUnityVersion(String value) {
        return value != null && UNITY_VERSION_PATTERN.matcher(value).matches();
    }
}
