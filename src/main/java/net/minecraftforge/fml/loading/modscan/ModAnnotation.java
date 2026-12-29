package net.minecraftforge.fml.loading.modscan;

/** How scan data gives annotation values that are not plain constants. */
public class ModAnnotation {
    public static class EnumHolder {
        private final String desc, value;

        public EnumHolder(String desc, String value) {
            this.desc = desc;
            this.value = value;
        }

        public String getDesc() {
            return desc;
        }

        public String getValue() {
            return value;
        }
    }
}