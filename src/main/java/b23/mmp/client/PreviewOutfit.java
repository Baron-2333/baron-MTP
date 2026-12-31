package b23.mmp.client;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.random.RandomGenerator;

public final class PreviewOutfit<S, M> {
    private final Map<S, List<M>> choices = new HashMap<>();
    private final Map<S, M> selected = new HashMap<>();

    public PreviewOutfit(Map<S, List<M>> available) {
        available.forEach((key, values) -> choices.put(key, List.copyOf(values)));
    }

    public M get(S slot) { return selected.get(slot); }

    public void select(S slot, M material) {
        if (choices.getOrDefault(slot, List.of()).contains(material)) selected.put(slot, material);
    }

    public void randomize(RandomGenerator random) {
        choices.forEach((slot, values) -> {
            if (values.isEmpty()) return;
            M previous = selected.get(slot);
            int old = previous == null ? -1 : values.indexOf(previous);
            if (old < 0 || values.size() == 1) selected.put(slot, values.get(random.nextInt(values.size())));
            else {
                int i = random.nextInt(values.size() - 1);
                selected.put(slot, values.get(i >= old ? i + 1 : i));
            }
        });
    }
}
