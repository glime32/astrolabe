#version 330
#extension GL_ARB_separate_shader_objects : require

// Can't moj_import in things used during startup, when resource packs don't exist.
// This is a copy of dynamicimports.glsl
layout(std140) uniform DynamicTransforms {
    mat4 ModelViewMat;
    mat4 TextureMat;
    vec4 ColorModulator;
    vec3 ModelOffset;
};

layout(location = 0) in vec4 vertexColor;

layout(location = 0) out vec4 fragColor;

// Astrolabe : la barre de remplissage des sacs (fond noir opaque, barre #7087FF ou rouge) n'est pas dessinée.
bool barre(vec4 c) {
    vec3 v = floor(c.rgb * 255.0 + 0.5);
    return c.a == 1.0 && (v == vec3(0.0) || v == vec3(112.0, 135.0, 255.0) || v == vec3(255.0, 85.0, 85.0));
}

void main() {
    vec4 color = vertexColor;
    if (color.a == 0.0 || barre(color)) {
        discard;
    }
    fragColor = color * ColorModulator;
}
