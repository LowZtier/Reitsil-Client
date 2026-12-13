#version 120
uniform sampler2D currentFrame;
uniform sampler2D previousFrame;
uniform float persistence;
varying vec2 uv;
void main() {
    vec4 now = texture2D(currentFrame, uv);
    vec3 history = texture2D(previousFrame, uv).rgb;
    gl_FragColor = vec4(mix(now.rgb, history, persistence), now.a);
}
