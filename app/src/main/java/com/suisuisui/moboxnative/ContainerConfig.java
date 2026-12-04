package com.suisuisui.moboxnative;

import org.json.JSONException;
import org.json.JSONObject;

/** Persisted per-container settings for runtime, graphics preference and display resolution. */
public final class ContainerConfig {
    public final String id, name, runtimeId, graphicsBackend;
    public final int width, height;

    public ContainerConfig(String id, String name, String runtimeId, String graphicsBackend,
                           int width, int height) {
        if (id == null || !id.matches("[a-f0-9-]{36}")) throw new IllegalArgumentException("Invalid container ID");
        if (name == null || name.trim().isEmpty() || name.length() > 40
                || !name.matches("[A-Za-z0-9 _.-]+")) throw new IllegalArgumentException("Invalid container name");
        if (width < 640 || width > 3840 || height < 480 || height > 2160)
            throw new IllegalArgumentException("Resolution outside supported limits");
        if (graphicsBackend != null && !"auto".equals(graphicsBackend))
            throw new IllegalArgumentException("Only the automatic graphics profile is available until a backend is implemented and validated");
        this.id=id; this.name=name.trim();
        this.runtimeId=runtimeId == null ? "" : runtimeId;
        this.graphicsBackend="auto";
        this.width=width; this.height=height;
    }

    public ContainerConfig withRuntime(String value) {
        return new ContainerConfig(id,name,value,graphicsBackend,width,height);
    }

    public ContainerConfig withResolution(int newWidth, int newHeight) {
        return new ContainerConfig(id, name, runtimeId, graphicsBackend, newWidth, newHeight);
    }

    JSONObject toJson() throws JSONException {
        JSONObject o=new JSONObject();
        o.put("schema_version",1); o.put("id",id); o.put("name",name);
        o.put("runtime_id",runtimeId); o.put("graphics_backend",graphicsBackend);
        o.put("width",width); o.put("height",height);
        o.put("wine_prefix_state","pending_wine_initialization");
        return o;
    }

    static ContainerConfig fromJson(JSONObject o) throws JSONException {
        if (o.getInt("schema_version") != 1) throw new JSONException("Unsupported container schema");
        String backend = o.optString("graphics_backend", "auto");
        // Older builds persisted these names before a real graphics backend was available.
        // Normalize those placeholders so existing containers continue to open safely.
        if ("virgl".equals(backend) || "turnip".equals(backend) || "system".equals(backend)) {
            backend = "auto";
        }
        return new ContainerConfig(o.getString("id"),o.getString("name"),
            o.optString("runtime_id",""),backend,
            o.optInt("width",1280),o.optInt("height",720));
    }
}
