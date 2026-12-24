package info.mudbourn.mmstweaks.playerlist;

import java.util.List;
import java.util.Objects;

public final class PlayerListStyle {

    public String name = "";
    public int updateTicks = 20;
    public Frames header = new Frames();
    public Frames footer = new Frames();

    public static final class Frames {

        public int changeRate = 1;
        public List<List<String>> frames = List.of();

        public Frames() {
        }

        private Frames(
            int changeRate,
            List<List<String>> frames
        ) {
            this.changeRate = changeRate;
            this.frames = frames;
        }

        public String at(int step) {
            if (frames.isEmpty()) {
                return "";
            }
            int frame = step / Math.max(
                changeRate,
                1
            ) % frames.size();
            return String.join(
                "\n",
                frames.get(frame)
            );
        }

        private boolean valid() {
            return frames != null && frames.stream().allMatch(
                lines -> lines != null && lines.stream().allMatch(Objects::nonNull)
            );
        }
    }

    public boolean valid() {
        return name != null
            && header != null
            && header.valid()
            && footer != null
            && footer.valid();
    }

    public static PlayerListStyle standard() {
        PlayerListStyle style = new PlayerListStyle();
        style.name = "Default";
        style.header = header("{title}");
        style.footer = new Frames(
            1,
            List.of(footer("{tps} &8| {ping}"))
        );
        return style;
    }

    public static PlayerListStyle animated() {
        PlayerListStyle style = new PlayerListStyle();
        style.name = "Animated";
        style.updateTicks = 2;
        style.header = header("{rainbow}");
        style.footer = new Frames(
            20,
            List.of(
                footer("{tps} &8| {ping}"),
                footer("{health} &8| {playtime}"),
                footer("{time} &8| {world}")
            )
        );
        return style;
    }

    private static Frames header(String title) {
        return new Frames(
            1,
            List.of(List.of(
                "",
                title,
                "",
                "&#555555&m        &#555555[ &#FF5555{online}&#666666/&#FF5555{max}&#555555 ]&m        ",
                ""
            ))
        );
    }

    private static List<String> footer(String content) {
        return List.of(
            "",
            "&#555555&m                          ",
            "",
            content,
            ""
        );
    }
}
