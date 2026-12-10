#version 150

uniform vec4 ColorModulator;
uniform float GameTime;
in vec2 flowUV;
in vec4 vertexColor;
in float viewDistance;
out vec4 fragColor;

void main() {
    // GameTime is normalized to a 24000-tick day. Adding time to the phase
    // moves the bands from the item (positive U) toward the intake (U=0).
    float time = GameTime * 1200.0;
    float u = flowUV.x;
    float v = flowUV.y * 2.0 - 1.0;
    float envelope = 1.0 - smoothstep(0.05, 1.0, abs(v));
    float core = exp(-12.0 * v * v);
    float phase = fract(u * 0.72 + time * 2.4 + v * v * 0.32);
    float band = smoothstep(0.06, 0.20, phase) * (1.0 - smoothstep(0.30, 0.62, phase));
    float filament = pow(0.5 + 0.5 * sin(u * 2.6 + time * 8.0 + v * 18.0), 5.0);
    float fade = 1.0 - smoothstep(48.0, 76.0, viewDistance);
    float alpha = envelope * (0.075 + 0.20 * core + 0.36 * band + 0.12 * filament) * vertexColor.a * fade;
    vec3 color = mix(vertexColor.rgb * 0.75, vec3(0.83, 0.98, 1.0), clamp(core * 0.5 + band * 0.5, 0.0, 1.0));
    if (alpha < 0.005) discard;
    fragColor = vec4(color, alpha) * ColorModulator;
}
