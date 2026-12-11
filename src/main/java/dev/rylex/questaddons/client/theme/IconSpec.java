package dev.rylex.questaddons.client.theme;

import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

public final class IconSpec {
    private final List<Layer> layers;

    private IconSpec(List<Layer> layers) {
        this.layers = layers;
    }

    public static IconSpec parse(String raw) {
        List<Layer> layers = new ArrayList<>();
        String trimmed = raw == null ? "" : raw.trim();
        if (!trimmed.isEmpty()) {
            for (String part : trimmed.split("\\s*\\+\\s*")) {
                if (!part.isBlank()) {
                    layers.add(Layer.parse(part.trim()));
                }
            }
        }
        return new IconSpec(layers);
    }

    public static IconSpec of(List<Layer> layers) {
        return new IconSpec(new ArrayList<>(layers));
    }

    public List<Layer> layers() {
        return layers;
    }

    public IconSpec copy() {
        List<Layer> copy = new ArrayList<>();
        layers.forEach(layer -> copy.add(layer.copy()));
        return new IconSpec(copy);
    }

    public void move(int index, int by) {
        int target = index + by;
        if (index < 0 || index >= layers.size() || target < 0 || target >= layers.size()) {
            return;
        }
        Layer layer = layers.remove(index);
        layers.add(target, layer);
    }

    public String text() {
        return layers.stream().map(Layer::text).collect(Collectors.joining(" + "));
    }

    @Override
    public String toString() {
        return text();
    }

    public static final class Layer {
        private String base;
        private final LinkedHashMap<String, String> props;

        public Layer(String base, Map<String, String> props) {
            this.base = base;
            this.props = new LinkedHashMap<>(props);
        }

        public static Layer parse(String text) {
            String[] parts = text.split("; ");
            String base = parts[0].trim();
            LinkedHashMap<String, String> props = new LinkedHashMap<>();
            for (int i = 1; i < parts.length; i++) {
                String part = parts[i].trim();
                if (part.isEmpty()) {
                    continue;
                }
                String[] pair = part.split("=", 2);
                props.put(pair[0].trim(), pair.length == 1 ? "" : pair[1].trim());
            }
            return new Layer(base, props);
        }

        public String base() {
            return base;
        }

        public void setBase(String base) {
            this.base = base.trim();
        }

        public Map<String, String> props() {
            return props;
        }

        public String prop(String key) {
            return props.get(key);
        }

        public boolean flag(String key) {
            String value = props.get(key);
            return value != null && (value.isEmpty() || value.equals("1") || value.equalsIgnoreCase("true"));
        }

        public void setProp(String key, String value) {
            if (value == null) {
                props.remove(key);
            } else {
                props.put(key, value);
            }
        }

        public void setFlag(String key, boolean on) {
            setProp(key, on ? "" : null);
        }

        public Layer copy() {
            return new Layer(base, props);
        }

        public String text() {
            StringBuilder builder = new StringBuilder(base.isEmpty() ? "none" : base);
            props.forEach((key, value) -> {
                builder.append("; ").append(key);
                if (!value.isEmpty()) {
                    builder.append('=').append(value);
                }
            });
            return builder.toString();
        }
    }
}
