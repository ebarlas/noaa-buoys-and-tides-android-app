package barlas.noaa.android.sound;

import barlas.noaa.R;

public class SoundRepository {

    private static final String[] SOUND_NAMES = {"Carme", "Ceres", "Elara", "Europa", "Iapetus", "Io", "Rhea", "Salacia", "Titan"};
    private static final String[] SOUND_OPTIONS = new String[SOUND_NAMES.length + 1];

    private static final int[] SOUND_RESOURCES = {R.raw.carme, R.raw.ceres, R.raw.elara, R.raw.europa, R.raw.iapetus, R.raw.io, R.raw.rhea, R.raw.salacia, R.raw.titan};

    static {
        SOUND_OPTIONS[0] = "None";
        System.arraycopy(SOUND_NAMES, 0, SOUND_OPTIONS, 1, SOUND_NAMES.length);
    }

    public static int findIndex(String name) {
        for (int i=0; i<SOUND_NAMES.length; i++) {
            if (SOUND_NAMES[i].equalsIgnoreCase(name)) {
                return i;
            }
        }

        return -1;
    }

    public static int findResource(String name) {
        Integer index = findIndex(name);
        return index < 0 ? index : SOUND_RESOURCES[index];
    }

    public static Integer getResource(int index) {
        return SOUND_RESOURCES[index];
    }

    public static String getName(int index) {
        return SOUND_NAMES[index];
    }

    public static String[] names() {
        return SOUND_NAMES;
    }

    public static String[] options() {
        return SOUND_OPTIONS;
    }

}
