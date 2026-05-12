package cobolcheck;

/**
 * COBOLのデータ項目定義を表すクラス。
 */
public class CobolDataItem {

    private final int level;
    private final String name;
    private final String picture;
    private final DataType dataType;
    private final int lineNumber;

    public CobolDataItem(int level, String name, String picture, DataType dataType, int lineNumber) {
        this.level = level;
        this.name = name;
        this.picture = picture;
        this.dataType = dataType;
        this.lineNumber = lineNumber;
    }

    public int getLevel() {
        return level;
    }

    public String getName() {
        return name;
    }

    public String getPicture() {
        return picture;
    }

    public DataType getDataType() {
        return dataType;
    }

    public int getLineNumber() {
        return lineNumber;
    }

    @Override
    public String toString() {
        return String.format("Level:%02d %s PIC(%s) TYPE=%s [行:%d]",
                level, name, picture != null ? picture : "なし", dataType.getDisplayName(), lineNumber);
    }
}
