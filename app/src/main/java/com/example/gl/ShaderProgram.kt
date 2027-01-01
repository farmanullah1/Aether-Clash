package com.example.gl

import android.opengl.GLES30
import android.util.Log

private const val TAG = "ShaderProgram"

class MainPbrShader {
    val programId: Int

    val uMvpLoc: Int
    val uModelLoc: Int
    val uNormalMatLoc: Int
    val uLightSpaceMatrixLoc: Int
    val uShadowMapLoc: Int
    val uShadowEnabledLoc: Int
    val uCameraPosLoc: Int
    val uBaseColorLoc: Int
    val uSecondaryColorLoc: Int
    val uEmissiveColorLoc: Int
    val uEmissiveStrengthLoc: Int
    val uMetalnessLoc: Int
    val uRoughnessLoc: Int
    val uSubsurfaceLoc: Int
    val uPatternTypeLoc: Int
    val uTimeLoc: Int
    val uVisualStyleLoc: Int
    val uKeyLightDirLoc: Int
    val uKeyLightColorLoc: Int
    val uRimLightColorLoc: Int
    val uAmbientColorLoc: Int
    val uSkyTopColorLoc: Int
    val uSkyBottomColorLoc: Int
    val uPointLightPos0Loc: Int
    val uPointLightColor0Loc: Int
    val uPointLightPos1Loc: Int
    val uPointLightColor1Loc: Int
    val uFogColorLoc: Int
    val uFogDensityLoc: Int
    val uAlphaLoc: Int
    val uHdrEncodeScaleLoc: Int
    val uShadowFilterModeLoc: Int
    val uGroundAoStrengthLoc: Int
    val uRimBoostScaleLoc: Int
    val uWeatherIntensityLoc: Int

    init {
        programId = compileAndLink(VERTEX_SHADER, FRAGMENT_SHADER)
        uMvpLoc = GLES30.glGetUniformLocation(programId, "uMVP")
        uModelLoc = GLES30.glGetUniformLocation(programId, "uModel")
        uNormalMatLoc = GLES30.glGetUniformLocation(programId, "uNormalMat")
        uLightSpaceMatrixLoc = GLES30.glGetUniformLocation(programId, "uLightSpaceMatrix")
        uShadowMapLoc = GLES30.glGetUniformLocation(programId, "uShadowMap")
        uShadowEnabledLoc = GLES30.glGetUniformLocation(programId, "uShadowEnabled")
        uCameraPosLoc = GLES30.glGetUniformLocation(programId, "uCameraPos")
        uBaseColorLoc = GLES30.glGetUniformLocation(programId, "uBaseColor")
        uSecondaryColorLoc = GLES30.glGetUniformLocation(programId, "uSecondaryColor")
        uEmissiveColorLoc = GLES30.glGetUniformLocation(programId, "uEmissiveColor")
        uEmissiveStrengthLoc = GLES30.glGetUniformLocation(programId, "uEmissiveStrength")
        uMetalnessLoc = GLES30.glGetUniformLocation(programId, "uMetalness")
        uRoughnessLoc = GLES30.glGetUniformLocation(programId, "uRoughness")
        uSubsurfaceLoc = GLES30.glGetUniformLocation(programId, "uSubsurface")
        uPatternTypeLoc = GLES30.glGetUniformLocation(programId, "uPatternType")
        uTimeLoc = GLES30.glGetUniformLocation(programId, "uTime")
        uVisualStyleLoc = GLES30.glGetUniformLocation(programId, "uVisualStyle")
        uKeyLightDirLoc = GLES30.glGetUniformLocation(programId, "uKeyLightDir")
        uKeyLightColorLoc = GLES30.glGetUniformLocation(programId, "uKeyLightColor")
        uRimLightColorLoc = GLES30.glGetUniformLocation(programId, "uRimLightColor")
        uAmbientColorLoc = GLES30.glGetUniformLocation(programId, "uAmbientColor")
        uSkyTopColorLoc = GLES30.glGetUniformLocation(programId, "uSkyTopColor")
        uSkyBottomColorLoc = GLES30.glGetUniformLocation(programId, "uSkyBottomColor")
        uPointLightPos0Loc = GLES30.glGetUniformLocation(programId, "uPointLightPos0")
        uPointLightColor0Loc = GLES30.glGetUniformLocation(programId, "uPointLightColor0")
        uPointLightPos1Loc = GLES30.glGetUniformLocation(programId, "uPointLightPos1")
        uPointLightColor1Loc = GLES30.glGetUniformLocation(programId, "uPointLightColor1")
        uFogColorLoc = GLES30.glGetUniformLocation(programId, "uFogColor")
        uFogDensityLoc = GLES30.glGetUniformLocation(programId, "uFogDensity")
        uAlphaLoc = GLES30.glGetUniformLocation(programId, "uAlpha")
        uHdrEncodeScaleLoc = GLES30.glGetUniformLocation(programId, "uHdrEncodeScale")
        uShadowFilterModeLoc = GLES30.glGetUniformLocation(programId, "uShadowFilterMode")
        uGroundAoStrengthLoc = GLES30.glGetUniformLocation(programId, "uGroundAoStrength")
        uRimBoostScaleLoc = GLES30.glGetUniformLocation(programId, "uRimBoostScale")
        uWeatherIntensityLoc = GLES30.glGetUniformLocation(programId, "uWeatherIntensity")
    }

    fun use() {
        GLES30.glUseProgram(programId)
    }

    fun release() {
        GLES30.glDeleteProgram(programId)
    }

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
            layout(location = 0) in vec3 aPosition;
            layout(location = 1) in vec3 aNormal;
            layout(location = 2) in vec2 aTexCoord;

            uniform mat4 uMVP;
            uniform mat4 uModel;
            uniform mat3 uNormalMat;
            uniform mat4 uLightSpaceMatrix;

            out vec3 vWorldPos;
            out vec3 vWorldNormal;
            out vec2 vTexCoord;
            out vec4 vLightSpacePos;

            void main() {
                vec4 worldPos = uModel * vec4(aPosition, 1.0);
                vWorldPos = worldPos.xyz;
                vWorldNormal = normalize(uNormalMat * aNormal);
                vTexCoord = aTexCoord;
                vLightSpacePos = uLightSpaceMatrix * worldPos;
                gl_Position = uMVP * vec4(aPosition, 1.0);
            }
        """

        // Linearizes sRGB catalog uniforms, evaluates physically-grounded PBR/Cel/Neon lighting,
        // and encodes into either RGBA16F (1.0x) or RGBA8 (0.5x) linear HDR render target.
        private const val FRAGMENT_SHADER = """#version 300 es
            precision highp float;

            in vec3 vWorldPos;
            in vec3 vWorldNormal;
            in vec2 vTexCoord;
            in vec4 vLightSpacePos;

            uniform sampler2D uShadowMap;
            uniform float uShadowEnabled;

            uniform vec3 uCameraPos;
            uniform vec3 uBaseColor;
            uniform vec3 uSecondaryColor;
            uniform vec3 uEmissiveColor;
            uniform float uEmissiveStrength;
            uniform float uMetalness;
            uniform float uRoughness;
            uniform float uSubsurface;
            uniform int uPatternType;
            uniform float uTime;
            uniform int uVisualStyle;

            uniform vec3 uKeyLightDir;
            uniform vec3 uKeyLightColor;
            uniform vec3 uRimLightColor;
            uniform vec3 uAmbientColor;
            uniform vec3 uSkyTopColor;
            uniform vec3 uSkyBottomColor;
            uniform vec3 uPointLightPos0;
            uniform vec3 uPointLightColor0;
            uniform vec3 uPointLightPos1;
            uniform vec3 uPointLightColor1;

            uniform vec3 uFogColor;
            uniform float uFogDensity;
            uniform float uAlpha;
            uniform float uHdrEncodeScale;
            uniform int uShadowFilterMode;
            uniform float uGroundAoStrength;
            uniform float uRimBoostScale;
            uniform float uWeatherIntensity;

            out vec4 fragColor;

            vec3 srgbToLinear(vec3 c) {
                vec3 x = max(c, vec3(0.0));
                return x * (x * (x * 0.305306011 + 0.682171111) + 0.012522878);
            }

            float interleavedGradientNoise(vec2 fragCoord) {
                return fract(52.9829189 * fract(dot(fragCoord, vec2(0.06711056, 0.00583715))));
            }

            vec3 encodeHdr(vec3 linearCol) {
                vec3 scaled = max(linearCol * uHdrEncodeScale, vec3(0.0));
                if (uHdrEncodeScale < 0.9) {
                    scaled = clamp(scaled, 0.0, 1.0);
                }
                return scaled;
            }

            float calcShadow(vec4 lightSpacePos, vec3 N, vec3 L) {
                if (uShadowEnabled < 0.5) return 1.0;
                vec3 projCoords = lightSpacePos.xyz / max(lightSpacePos.w, 0.0001);
                projCoords = projCoords * 0.5 + 0.5;
                if (projCoords.z > 1.0 || projCoords.x < 0.02 || projCoords.x > 0.98 || projCoords.y < 0.02 || projCoords.y > 0.98) {
                    return 1.0;
                }
                float ndotl = max(dot(N, L), 0.0);
                float bias = max(0.0042 * (1.0 - ndotl), 0.0011);
                vec2 texelSize = 1.0 / vec2(textureSize(uShadowMap, 0));
                if (uShadowFilterMode <= 0) {
                    float shadow = 0.0;
                    for (int x = 0; x <= 1; ++x) {
                        for (int y = 0; y <= 1; ++y) {
                            vec2 offset = (vec2(float(x), float(y)) - 0.5) * texelSize * 1.35;
                            float closestDepth = texture(uShadowMap, projCoords.xy + offset).r;
                            shadow += (projCoords.z - bias > closestDepth) ? 0.18 : 1.0;
                        }
                    }
                    return shadow * 0.25;
                }
                // Interleaved gradient noise yields smoother blue-noise-like soft shadows at lower ALU cost
                float angle = interleavedGradientNoise(gl_FragCoord.xy) * 6.2831853;
                float ca = cos(angle);
                float sa = sin(angle);
                mat2 rot = mat2(ca, -sa, sa, ca);
                if (uShadowFilterMode == 1) {
                    vec2 taps[5] = vec2[5](
                        vec2(0.0, 0.0),
                        vec2(-0.78, -0.58),
                        vec2(0.76, -0.45),
                        vec2(-0.42, 0.82),
                        vec2(0.65, 0.62)
                    );
                    float sum = 0.0;
                    for (int i = 0; i < 5; ++i) {
                        vec2 off = rot * taps[i] * texelSize * 1.75;
                        float closestDepth = texture(uShadowMap, projCoords.xy + off).r;
                        sum += (projCoords.z - bias > closestDepth) ? 0.18 : 1.0;
                    }
                    return sum * 0.20;
                }
                vec2 poisson[9] = vec2[9](
                    vec2(0.0, 0.0),
                    vec2(-0.94, -0.34),
                    vec2(0.92, -0.28),
                    vec2(-0.24, 0.95),
                    vec2(0.32, -0.92),
                    vec2(-0.68, 0.62),
                    vec2(0.66, 0.68),
                    vec2(-0.56, -0.78),
                    vec2(0.58, -0.72)
                );
                float sum9 = 0.0;
                for (int i = 0; i < 9; ++i) {
                    vec2 off = rot * poisson[i] * texelSize * 2.15;
                    float closestDepth = texture(uShadowMap, projCoords.xy + off).r;
                    sum9 += (projCoords.z - bias > closestDepth) ? 0.18 : 1.0;
                }
                return sum9 / 9.0;
            }

            vec3 evalPointLight(vec3 pPos, vec3 pColorLin, vec3 N, vec3 V, vec3 diffuseCol, float shininess, vec3 F) {
                if (dot(pColorLin, pColorLin) < 0.0004) return vec3(0.0);
                vec3 toL = pPos - vWorldPos;
                float dist2 = max(dot(toL, toL), 0.14);
                float invDist = inversesqrt(dist2);
                vec3 L = toL * invDist;
                float ndotl = dot(N, L);
                if (ndotl <= 0.0) return vec3(0.0);
                float atten = 1.0 / (1.0 + 0.72 * dist2);
                vec3 H = normalize(V + L);
                float spec = pow(max(dot(N, H), 0.0), shininess * 0.55) * 0.42;
                return (diffuseCol * ndotl + F * spec) * pColorLin * atten * 2.1;
            }

            void main() {
                vec3 N = normalize(vWorldNormal);
                vec3 V = normalize(uCameraPos - vWorldPos);
                vec3 L = normalize(uKeyLightDir);
                vec3 H = normalize(V + L);

                vec3 baseLin = srgbToLinear(uBaseColor);
                vec3 secLin = srgbToLinear(uSecondaryColor);
                vec3 emisBaseLin = srgbToLinear(uEmissiveColor);

                vec3 keyLightLin = srgbToLinear(uKeyLightColor);
                vec3 rimLightLin = srgbToLinear(uRimLightColor);
                vec3 ambientLin = srgbToLinear(uAmbientColor);
                vec3 skyTopLin = srgbToLinear(uSkyTopColor);
                vec3 skyBotLin = srgbToLinear(uSkyBottomColor);
                vec3 pLight0Lin = srgbToLinear(uPointLightColor0);
                vec3 pLight1Lin = srgbToLinear(uPointLightColor1);
                vec3 fogLin = srgbToLinear(uFogColor);

                vec3 albedo = baseLin;
                float rough = clamp(uRoughness, 0.06, 0.98);
                float metal = clamp(uMetalness, 0.0, 1.0);
                vec3 emissive = emisBaseLin * uEmissiveStrength;

                if (uPatternType == 1) {
                    float weaveX = sin(vWorldPos.x * 92.0 + vWorldPos.y * 22.0);
                    float weaveY = cos(vWorldPos.y * 92.0 + vWorldPos.z * 22.0);
                    N = normalize(N + vec3(weaveX * 0.055, weaveY * 0.055, 0.0));
                    albedo *= (0.93 + 0.07 * weaveX * weaveY);
                } else if (uPatternType == 2) {
                    float radialDist = length(vWorldPos.xz);
                    float gridFade = 1.0 - smoothstep(7.0, 15.5, radialDist);
                    float gx = abs(fract(vWorldPos.x * 0.8) - 0.5);
                    float gz = abs(fract(vWorldPos.z * 0.8) - 0.5);
                    float seamMask = smoothstep(0.455, 0.495, max(gx, gz)) * gridFade;
                    float line = smoothstep(0.478, 0.497, max(gx, gz)) * gridFade;
                    float ringPulse = 0.90 + 0.10 * sin(uTime * 1.9);
                    float centerRing = (1.0 - smoothstep(0.035, 0.095, abs(radialDist - 3.6))) * ringPulse;
                    float innerRing = (1.0 - smoothstep(0.02, 0.065, abs(radialDist - 1.15))) * 0.40 * ringPulse;
                    float edgeDist = abs(abs(vWorldPos.x) - 6.35);
                    float cornerLine = (1.0 - smoothstep(0.02, 0.075, edgeDist)) * (1.0 - smoothstep(1.9, 2.5, abs(vWorldPos.z)));
                    float mask = clamp(line * 0.36 + centerRing * 0.84 + innerRing, 0.0, 1.0);
                    float wetLvl = clamp(uWeatherIntensity, 0.0, 1.0);
                    // Multi-frequency puddle map creates mirror-slick wet pools beside matte scuffed stone
                    float pn1 = sin(vWorldPos.x * 0.95 + vWorldPos.z * 0.72) * cos(vWorldPos.z * 1.18 - vWorldPos.x * 0.65);
                    float pn2 = sin(vWorldPos.x * 2.35 - vWorldPos.z * 1.85) * 0.5;
                    float puddle = smoothstep(0.08 - wetLvl * 0.38, 0.58 - wetLvl * 0.22, pn1 + pn2 * 0.45) * gridFade;
                    float floorScuff = 0.5 + 0.5 * sin(vWorldPos.x * 3.7 + vWorldPos.z * 2.9) * cos(vWorldPos.z * 4.3 - vWorldPos.x * 1.9);
                    // Animated concentric water ripples inside wet puddles & storm rain rings
                    float ripCellX = fract(vWorldPos.x * 0.9) - 0.5;
                    float ripCellZ = fract(vWorldPos.z * 0.9) - 0.5;
                    float ripD = length(vec2(ripCellX, ripCellZ));
                    float ripPhase = fract(uTime * (0.45 + wetLvl * 0.65) + sin(floor(vWorldPos.x * 0.9) * 12.9 + floor(vWorldPos.z * 0.9) * 78.2) * 0.5);
                    float rainRipple = (1.0 - smoothstep(0.0, 0.055, abs(ripD - ripPhase * 0.42))) * (1.0 - ripPhase) * puddle * (0.28 + wetLvl * 0.72);
                    float rippleWave = pow(max(0.0, sin(radialDist * 2.4 - uTime * 2.2)), 10.0) * (1.0 - smoothstep(2.8, 6.2, radialDist)) * 0.14;
                    vec2 puddleGrad = vec2(
                        cos(vWorldPos.x * 3.2 + uTime * 1.7) * 0.025 + ripCellX * rainRipple * 0.45,
                        cos(vWorldPos.z * 3.6 - uTime * 1.5) * 0.025 + ripCellZ * rainRipple * 0.45
                    );
                    N = normalize(N + vec3(puddleGrad.x * puddle, 0.0, puddleGrad.y * puddle));
                    // Crevice dirt darkening in tile seams + glossy darkening in wet puddles
                    albedo *= (1.0 - seamMask * 0.22);
                    albedo *= mix(1.0, 0.76, puddle * (0.45 + wetLvl * 0.55));
                    rough = clamp(mix(rough + (floorScuff - 0.5) * 0.18 - centerRing * 0.08, 0.075, puddle * (0.65 + wetLvl * 0.35)), 0.06, 0.96);
                    metal = clamp(mix(metal, max(metal, 0.56), puddle * (0.55 + wetLvl * 0.45)), 0.0, 1.0);
                    albedo = mix(albedo, secLin, mask * 0.52);
                    albedo = mix(albedo, rimLightLin, cornerLine * 0.48);
                    emissive += secLin * mask * 0.38 + rimLightLin * (cornerLine * 0.44 + rippleWave + rainRipple * 0.16);
                } else if (uPatternType == 3) {
                    float py = abs(fract(vWorldPos.y * 3.2) - 0.5);
                    float pxz = abs(fract(vWorldPos.x * 4.5 + vWorldPos.z * 4.5) - 0.5);
                    float panel = smoothstep(0.455, 0.492, py);
                    float rivet = smoothstep(0.46, 0.495, pxz);
                    float crevice = smoothstep(0.478, 0.50, max(py, pxz));
                    float edgeWear = smoothstep(0.40, 0.46, py) * (1.0 - crevice) * clamp(metal + 0.25, 0.0, 1.0);
                    float bevel = panel * 0.65 + rivet * 0.25;
                    float grime = smoothstep(0.55, 0.0, vWorldPos.y) * 0.18 + crevice * 0.24;
                    albedo = mix(albedo, secLin, bevel * 0.38);
                    albedo = mix(albedo, albedo * 0.52, grime);
                    albedo = mix(albedo, vec3(0.76, 0.80, 0.86), edgeWear * 0.18);
                    rough = clamp(rough + panel * 0.10 + grime * 0.22 - rivet * 0.05 - edgeWear * 0.14, 0.06, 0.98);
                    N = normalize(N + vec3(sin(vWorldPos.x * 44.0) * 0.028, sin(vWorldPos.y * 44.0) * 0.052, 0.0));
                } else if (uPatternType == 4) {
                    float wave = 0.5 + 0.5 * sin(vWorldPos.x * 2.5 + uTime * 2.4) * cos(vWorldPos.z * 2.5 - uTime * 1.8);
                    float wave2 = 0.5 + 0.5 * sin(vWorldPos.y * 5.2 - uTime * 4.6);
                    emissive += emisBaseLin * (0.32 + 0.62 * wave + 0.26 * wave2);
                } else if (uPatternType == 5) {
                    float edge = sin(vTexCoord.x * 3.14159) * (1.0 - abs(vTexCoord.y - 0.5) * 1.7);
                    float arcAlpha = clamp(edge * uAlpha, 0.0, 1.0);
                    vec3 slashCol = mix(baseLin, emisBaseLin, vTexCoord.x) * (1.15 + uEmissiveStrength * 0.85);
                    fragColor = vec4(encodeHdr(slashCol), arcAlpha);
                    return;
                } else if (uPatternType == 6) {
                    vec2 p = vTexCoord * 2.0 - 1.0;
                    float r = length(p);
                    float ang = atan(p.y, p.x);
                    float veins = abs(sin(ang * 7.0 + r * 6.5));
                    float crackMask = smoothstep(0.86, 0.98, veins) * (1.0 - smoothstep(0.30, 0.96, r));
                    float core = (1.0 - smoothstep(0.0, 0.36, r)) * 0.65;
                    float alphaOut = clamp((crackMask + core) * uAlpha, 0.0, 1.0);
                    vec3 fissureCol = mix(baseLin, emisBaseLin * (1.1 + uEmissiveStrength * 0.85), crackMask * 0.85 + core);
                    fragColor = vec4(encodeHdr(fissureCol), alphaOut);
                    return;
                } else if (uPatternType == 7) {
                    vec2 p = vTexCoord * 2.0 - 1.0;
                    float r2 = dot(p, p);
                    float soft = exp(-r2 * 4.4) * (1.0 - smoothstep(0.62, 1.0, r2));
                    fragColor = vec4(encodeHdr(baseLin), soft * uAlpha);
                    return;
                } else if (uPatternType == 8) {
                    // Interior-mapped parallax skyscraper windows with recessed lit rooms + reflective Fresnel glass
                    vec2 tileCoord = vec2(vWorldPos.x * 1.65 + vWorldPos.z * 0.85, vWorldPos.y * 1.55);
                    vec2 cellId = floor(tileCoord);
                    vec2 cellUv = fract(tileCoord);
                    float mullion = smoothstep(0.41, 0.45, max(abs(cellUv.x - 0.5), abs(cellUv.y - 0.5)));
                    float roomSeed = fract(sin(dot(cellId, vec2(127.1, 311.7))) * 43758.5453);
                    float roomLit = step(0.42, roomSeed);
                    // Parallax ray projection into recessed room box behind the window pane
                    vec2 parallaxShift = clamp(V.xy / max(abs(V.z) + 0.55, 0.35), vec2(-0.45), vec2(0.45)) * 0.34;
                    vec2 interiorUv = clamp(cellUv - parallaxShift, vec2(0.0), vec2(1.0));
                    float backWall = 1.0 - smoothstep(0.18, 0.55, abs(interiorUv.y - 0.48)) * 0.45;
                    float ceilingBand = smoothstep(0.68, 0.92, interiorUv.y);
                    float floorBand = smoothstep(0.28, 0.04, interiorUv.y);
                    float furniture = step(0.56, fract(roomSeed * 17.3)) * (1.0 - smoothstep(0.22, 0.36, interiorUv.y)) * step(0.32, abs(interiorUv.x - 0.5));
                    vec3 warmLamp = vec3(1.0, 0.78, 0.46);
                    vec3 coolOffice = mix(secLin, rimLightLin, 0.55);
                    vec3 roomTone = mix(warmLamp, coolOffice, step(0.62, fract(roomSeed * 7.1)));
                    float roomLightFlicker = 0.92 + 0.08 * sin(uTime * 1.8 + roomSeed * 25.0);
                    vec3 interiorCol = roomTone * (0.36 + 0.52 * backWall + 0.35 * ceilingBand - 0.25 * floorBand) * (1.0 - furniture * 0.58) * roomLightFlicker;
                    float glassMask = 1.0 - mullion;
                    albedo = mix(baseLin * 0.72, baseLin * 0.22, glassMask);
                    rough = mix(0.52, 0.08, glassMask);
                    metal = mix(0.48, 0.88, glassMask);
                    emissive += interiorCol * roomLit * glassMask * (0.38 + uEmissiveStrength * 0.85);
                }

                float shadow = calcShadow(vLightSpacePos, N, L);
                float NdotL = max(dot(N, L), 0.0);
                float NdotV = max(dot(N, V), 0.0);
                float NdotH = max(dot(N, H), 0.0);
                float omv = 1.0 - NdotV;
                float omv2 = omv * omv;
                float fresnel = omv2 * omv2;
                vec3 F0 = mix(vec3(0.04), albedo, metal);
                vec3 F = F0 + (1.0 - F0) * fresnel;

                vec3 R = reflect(-V, N);
                float envT = clamp(R.y * 0.5 + 0.5, 0.0, 1.0);
                // Analytical HDRI sky IBL with horizon cloud band & solar specular lobe
                float envSun = pow(max(dot(R, L), 0.0), mix(18.0, 4.0, rough));
                float envHorizon = exp(-abs(R.y - 0.08) * 6.5);
                vec3 envReflect = mix(skyBotLin * 0.36, skyTopLin * 1.12 + rimLightLin * 0.24, smoothstep(0.1, 0.9, envT))
                    + keyLightLin * envSun * (0.48 * (1.0 - rough * 0.65))
                    + mix(skyBotLin, rimLightLin, 0.55) * envHorizon * 0.26;
                float specPower = 1.0 - rough;
                vec3 iblSpec = envReflect * F * (0.16 + 0.82 * metal) * specPower * specPower;

                float shininess = mix(220.0, 12.0, rough * rough);
                float specNorm = (shininess + 8.0) / 25.1327;
                float rim = omv2 * omv;
                float hemi = 0.5 + 0.5 * N.y;
                vec3 diffuseColor = albedo * (1.0 - metal);

                vec3 pointContrib = evalPointLight(uPointLightPos0, pLight0Lin, N, V, diffuseColor, shininess, F) +
                    evalPointLight(uPointLightPos1, pLight1Lin, N, V, diffuseColor, shininess, F);

                // Subtle anisotropic streak & clearcoat gloss on armor, visors, and blades (skipped on matte/non-metal)
                vec3 anisoSpec = vec3(0.0);
                if (metal > 0.05) {
                    const vec3 anisoT = vec3(0.0, 0.9701425, 0.2425356);
                    float anisoAxis = max(1.0 - abs(dot(N, anisoT) - dot(H, anisoT)), 0.0001);
                    float anisoBand = pow(anisoAxis, 14.0);
                    anisoSpec = keyLightLin * F * 0.28 * metal * (0.35 + 0.65 * shadow) * anisoBand * specPower;
                }
                vec3 clearcoatSpec = vec3(0.0);
                float clearcoatMask = (1.0 - smoothstep(0.14, 0.30, rough)) * (1.0 - uSubsurface);
                if (clearcoatMask > 0.01 && shadow > 0.01) {
                    clearcoatSpec = vec3(pow(max(NdotH, 0.0001), 180.0)) * keyLightLin * clearcoatMask * 0.42 * shadow;
                }

                // Subtle height-based ground AO anchors fighters and props onto the arena floor
                float groundAo = mix(1.0, mix(0.74, 1.0, smoothstep(0.0, 0.72, vWorldPos.y)), clamp(uGroundAoStrength, 0.0, 1.0));
                float rimPop = uRimBoostScale;
                // Crisp silhouette rim band with upward sky bias so fighters separate cleanly from dark stages
                float silhouetteContour = smoothstep(0.30, 0.88, rim) * mix(0.35, 1.0, clamp(N.y * 0.5 + 0.5, 0.0, 1.0));
                vec3 silhouetteLift = mix(rimLightLin, skyTopLin, 0.30) * silhouetteContour * 0.28 * rimPop;

                vec3 color;
                if (uVisualStyle == 1) {
                    // Tuned Cel-Shaded Anime with crisp 3-band lighting & clean silhouette rim
                    float lit = NdotL * shadow;
                    float band1 = smoothstep(0.16, 0.21, lit);
                    float band2 = smoothstep(0.55, 0.60, lit);
                    float toonTerm = 0.17 + 0.42 * band1 + 0.52 * band2;
                    vec3 toonDiffuse = diffuseColor * (keyLightLin * 1.18 + ambientLin * 0.35) * toonTerm;
                    float toonSpec = smoothstep(0.54, 0.61, pow(NdotH, shininess * 0.45)) * shadow;
                    vec3 specular = F * keyLightLin * toonSpec * (0.48 + 0.55 * specPower) + clearcoatSpec * 0.5;
                    float toonRim = smoothstep(0.46, 0.56, rim);
                    vec3 rimLight = rimLightLin * toonRim * 0.82 * rimPop + silhouetteLift * 0.65;
                    vec3 ambient = albedo * mix(ambientLin * 0.22, ambientLin * 0.54, hemi) * groundAo;
                    color = ambient + toonDiffuse + specular + iblSpec * 0.48 + rimLight + pointContrib * 0.85 + emissive;
                } else if (uVisualStyle == 2) {
                    // Tuned Neon Arcade with vivid Fresnel rim & energized metallic sheen
                    float lit = pow(NdotL, 1.12) * shadow;
                    vec3 directDiffuse = diffuseColor * keyLightLin * lit * 1.28;
                    vec3 specular = F * specNorm * pow(NdotH, shininess) * keyLightLin * (0.58 + 0.78 * specPower) * shadow + anisoSpec + clearcoatSpec;
                    vec3 rimLight = (rimLightLin * 1.56 + secLin * 0.38) * rim * (0.60 + 0.45 * specPower) * rimPop + silhouetteLift * 1.15;
                    vec3 ambient = albedo * mix(ambientLin * 0.16, ambientLin * 0.45, hemi) * groundAo;
                    color = ambient + directDiffuse + specular + iblSpec * 1.38 + rimLight + pointContrib * 1.25 + emissive * 1.28;
                } else {
                    // Crisp Stylized PBR: calibrated key/fill ratio, warm skin SSS, metallic sheen & rim separation
                    float wrapNdotL = max((dot(N, L) + 0.36) / 1.36, 0.0);
                    vec3 directDiffuse = diffuseColor * keyLightLin * NdotL * 1.54 * shadow;
                    if (uSubsurface > 0.01) {
                        vec3 sssTint = vec3(0.96, 0.32, 0.16) * uSubsurface * wrapNdotL * (1.0 - NdotL) * 0.56;
                        float backTrans = pow(max(dot(V, -L), 0.0), 3.0) * uSubsurface * 0.42;
                        directDiffuse += albedo * (sssTint + keyLightLin * backTrans) * (0.35 + 0.65 * shadow);
                    }
                    vec3 specular = F * specNorm * pow(NdotH, shininess) * keyLightLin * (0.50 + 0.80 * specPower) * shadow + anisoSpec + clearcoatSpec;
                    vec3 rimLight = (rimLightLin * 0.60 + skyTopLin * 0.26) * rim * (0.44 + 0.44 * specPower) * rimPop + silhouetteLift;
                    vec3 skyFill = mix(skyBotLin * 0.18, skyTopLin * 0.38, hemi);
                    vec3 ambient = albedo * (mix(ambientLin * 0.22, ambientLin * 0.62, hemi) + skyFill * 0.38) * groundAo;
                    color = ambient + directDiffuse + specular + iblSpec * 1.16 + rimLight + pointContrib + emissive;
                }

                // Floor arena spotlight focus & SSR-style Fresnel wet-sheen lift near duel zone
                if (uPatternType == 2) {
                    float arenaFocus = 1.0 - smoothstep(4.6, 12.2, length(vWorldPos.xz));
                    float ssrSheen = fresnel * metal * (0.32 + uWeatherIntensity * 0.24) * arenaFocus;
                    vec3 horizonRefl = mix(skyTopLin, rimLightLin, 0.48) + keyLightLin * pow(max(dot(R, L), 0.0), 12.0) * 0.35;
                    color = color * (0.46 + 0.54 * arenaFocus) + horizonRefl * ssrSheen;
                }

                // Depth + ground-hugging height fog blended with cool Rayleigh aerial scattering
                float dist = length(uCameraPos - vWorldPos);
                float heightAtten = exp(-max(vWorldPos.y, 0.0) * 0.42);
                float fogDist = dist * uFogDensity * (1.0 + uWeatherIntensity * 0.28);
                float distFog = 1.0 - exp(-(fogDist * fogDist));
                float groundMist = clamp(dist * 0.028 * heightAtten * (0.45 + uWeatherIntensity * 0.75), 0.0, 0.45);
                float fogFactor = clamp(distFog + groundMist * (1.0 - distFog), 0.0, 0.86);
                vec3 rayleighTint = mix(fogLin, vec3(0.32, 0.52, 0.88) * 0.45 + skyTopLin * 0.65, 0.34);
                vec3 aerialFog = mix(fogLin, rayleighTint, smoothstep(0.15, 0.85, fogFactor));
                color = mix(color, aerialFog, fogFactor);

                fragColor = vec4(encodeHdr(color), uAlpha);
            }
        """
    }
}

class ShadowDepthShader {
    val programId: Int
    val uLightMvpLoc: Int

    init {
        programId = compileAndLink(VERTEX_SHADER, FRAGMENT_SHADER)
        uLightMvpLoc = GLES30.glGetUniformLocation(programId, "uLightMVP")
    }

    fun use() { GLES30.glUseProgram(programId) }
    fun release() { GLES30.glDeleteProgram(programId) }

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
            layout(location = 0) in vec3 aPosition;
            uniform mat4 uLightMVP;
            void main() {
                gl_Position = uLightMVP * vec4(aPosition, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """#version 300 es
            precision mediump float;
            void main() {}
        """
    }
}

class OutlineShader {
    val programId: Int
    val uVpLoc: Int
    val uModelLoc: Int
    val uNormalMatLoc: Int
    val uOutlineWidthLoc: Int
    val uOutlineColorLoc: Int
    val uHdrEncodeScaleLoc: Int

    init {
        programId = compileAndLink(VERTEX_SHADER, FRAGMENT_SHADER)
        uVpLoc = GLES30.glGetUniformLocation(programId, "uVP")
        uModelLoc = GLES30.glGetUniformLocation(programId, "uModel")
        uNormalMatLoc = GLES30.glGetUniformLocation(programId, "uNormalMat")
        uOutlineWidthLoc = GLES30.glGetUniformLocation(programId, "uOutlineWidth")
        uOutlineColorLoc = GLES30.glGetUniformLocation(programId, "uOutlineColor")
        uHdrEncodeScaleLoc = GLES30.glGetUniformLocation(programId, "uHdrEncodeScale")
    }

    fun use() { GLES30.glUseProgram(programId) }
    fun release() { GLES30.glDeleteProgram(programId) }

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
            layout(location = 0) in vec3 aPosition;
            layout(location = 1) in vec3 aNormal;
            uniform mat4 uVP;
            uniform mat4 uModel;
            uniform mat3 uNormalMat;
            uniform float uOutlineWidth;
            void main() {
                vec4 worldPos = uModel * vec4(aPosition, 1.0);
                vec3 worldNormal = normalize(uNormalMat * aNormal);
                worldPos.xyz += worldNormal * uOutlineWidth;
                gl_Position = uVP * worldPos;
            }
        """

        private const val FRAGMENT_SHADER = """#version 300 es
            precision mediump float;
            uniform vec3 uOutlineColor;
            uniform float uHdrEncodeScale;
            out vec4 fragColor;
            void main() {
                vec3 x = max(uOutlineColor, vec3(0.0));
                vec3 lin = x * (x * (x * 0.305306011 + 0.682171111) + 0.012522878);
                fragColor = vec4(lin * uHdrEncodeScale, 1.0);
            }
        """
    }
}

class DebugBoxShader {
    val programId: Int
    val uMvpLoc: Int
    val uColorLoc: Int

    init {
        programId = compileAndLink(VERTEX_SHADER, FRAGMENT_SHADER)
        uMvpLoc = GLES30.glGetUniformLocation(programId, "uMVP")
        uColorLoc = GLES30.glGetUniformLocation(programId, "uColor")
    }

    fun use() { GLES30.glUseProgram(programId) }
    fun release() { GLES30.glDeleteProgram(programId) }

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
            layout(location = 0) in vec3 aPosition;
            uniform mat4 uMVP;
            void main() {
                gl_Position = uMVP * vec4(aPosition, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """#version 300 es
            precision mediump float;
            uniform vec4 uColor;
            out vec4 fragColor;
            void main() {
                fragColor = uColor;
            }
        """
    }
}

class SkyboxShader {
    val programId: Int
    val uTopColorLoc: Int
    val uBottomColorLoc: Int
    val uRimColorLoc: Int
    val uTimeLoc: Int
    val uThemeModeLoc: Int
    val uHdrEncodeScaleLoc: Int
    val uLightShaftStrengthLoc: Int
    val uWeatherIntensityLoc: Int

    init {
        programId = compileAndLink(VERTEX_SHADER, FRAGMENT_SHADER)
        uTopColorLoc = GLES30.glGetUniformLocation(programId, "uTopColor")
        uBottomColorLoc = GLES30.glGetUniformLocation(programId, "uBottomColor")
        uRimColorLoc = GLES30.glGetUniformLocation(programId, "uRimColor")
        uTimeLoc = GLES30.glGetUniformLocation(programId, "uTime")
        uThemeModeLoc = GLES30.glGetUniformLocation(programId, "uThemeMode")
        uHdrEncodeScaleLoc = GLES30.glGetUniformLocation(programId, "uHdrEncodeScale")
        uLightShaftStrengthLoc = GLES30.glGetUniformLocation(programId, "uLightShaftStrength")
        uWeatherIntensityLoc = GLES30.glGetUniformLocation(programId, "uWeatherIntensity")
    }

    fun use() { GLES30.glUseProgram(programId) }
    fun release() { GLES30.glDeleteProgram(programId) }

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
            layout(location = 0) in vec2 aPos;
            out vec2 vUv;
            void main() {
                vUv = aPos * 0.5 + 0.5;
                gl_Position = vec4(aPos, 0.999, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """#version 300 es
            precision highp float;
            in vec2 vUv;
            uniform vec3 uTopColor;
            uniform vec3 uBottomColor;
            uniform vec3 uRimColor;
            uniform float uTime;
            uniform int uThemeMode;
            uniform float uHdrEncodeScale;
            uniform float uLightShaftStrength;
            uniform float uWeatherIntensity;
            out vec4 fragColor;

            float hash(vec2 p) {
                return fract(sin(dot(p, vec2(127.1, 311.7))) * 43758.5453123);
            }

            float vnoise(vec2 p) {
                vec2 i = floor(p);
                vec2 f = fract(p);
                vec2 u = f * f * (3.0 - 2.0 * f);
                float a = hash(i);
                float b = hash(i + vec2(1.0, 0.0));
                float c = hash(i + vec2(0.0, 1.0));
                float d = hash(i + vec2(1.0, 1.0));
                return mix(mix(a, b, u.x), mix(c, d, u.x), u.y);
            }

            float fbm3(vec2 p) {
                float v = 0.0;
                float a = 0.5;
                mat2 rot = mat2(0.80, -0.60, 0.60, 0.80);
                for (int i = 0; i < 3; ++i) {
                    v += a * vnoise(p);
                    p = rot * p * 2.04;
                    a *= 0.5;
                }
                return v;
            }

            vec3 srgbToLinear(vec3 c) {
                vec3 x = max(c, vec3(0.0));
                return x * (x * (x * 0.305306011 + 0.682171111) + 0.012522878);
            }

            void main() {
                float t = clamp(vUv.y, 0.0, 1.0);
                float w = clamp(uWeatherIntensity, 0.0, 1.0);
                vec3 topLin = srgbToLinear(uTopColor);
                vec3 botLin = srgbToLinear(uBottomColor);
                vec3 rimLin = srgbToLinear(uRimColor);

                // Rayleigh atmospheric scattering zenith-to-horizon shift
                vec3 rayleighSky = mix(botLin, topLin * 0.92 + vec3(0.02, 0.05, 0.14), smoothstep(0.06, 0.92, t));
                vec3 sky = mix(rayleighSky, rayleighSky * 0.68, w * 0.45);
                float horizon = exp(-abs(vUv.y - 0.34) * 6.8);
                sky += mix(rimLin, vec3(0.95, 0.72, 0.48), 0.25) * horizon * (0.20 + 0.08 * (1.0 - w));

                // Subtle layered atmospheric horizon haze behind silhouettes
                float midHaze = exp(-abs(vUv.y - 0.42) * 10.5) * (0.72 + 0.28 * sin(vUv.x * 5.0 - uTime * 0.07));
                sky += mix(botLin, rimLin, 0.45) * midHaze * 0.14;

                if (uThemeMode == 0) {
                    // Layered drifting self-shadowed FBM cloud banks catching warm key/rim silver lining
                    vec2 uvCloud = vec2(vUv.x * 4.2 + uTime * (0.018 + w * 0.028), vUv.y * 2.8);
                    float dMain = fbm3(uvCloud);
                    float dLit = fbm3(uvCloud + vec2(-0.18, 0.14));
                    float cloudMask = smoothstep(0.32, 0.56, vUv.y) * (1.0 - smoothstep(0.80, 0.98, vUv.y));
                    float coverage = mix(0.46, 0.28, w);
                    float cloudAlpha = smoothstep(coverage, coverage + 0.34, dMain) * cloudMask;
                    float selfShadow = clamp(0.42 + (dMain - dLit) * 2.2, 0.18, 1.15);
                    float silverEdge = smoothstep(coverage, coverage + 0.10, dMain) * (1.0 - smoothstep(coverage + 0.10, coverage + 0.26, dMain));
                    vec3 cloudDark = mix(topLin * 0.42, botLin * 0.55, 0.4);
                    vec3 cloudLit = mix(rimLin, vec3(1.0, 0.88, 0.74), 0.42);
                    vec3 cloudCol = mix(cloudDark, cloudLit, selfShadow * (1.0 - w * 0.45)) + cloudLit * silverEdge * 0.28;
                    sky = mix(sky, cloudCol, cloudAlpha * (0.48 + w * 0.22));
                    float hazeBand = exp(-abs(vUv.y - 0.44) * 14.0) * (0.75 + 0.25 * sin(vUv.x * 6.0 + uTime * 0.06));
                    sky += rimLin * hazeBand * 0.10;
                } else if (uThemeMode == 1) {
                    vec2 starGrid = floor(vUv * vec2(120.0, 68.0));
                    float polarStar = step(0.995, hash(starGrid)) * smoothstep(0.45, 0.92, vUv.y);
                    float polarTwinkle = 0.55 + 0.45 * sin(uTime * 2.4 + hash(starGrid) * 18.0);
                    sky += vec3(0.82, 0.94, 1.0) * polarStar * polarTwinkle * 0.55;
                    float wave = sin(vUv.x * 8.0 + uTime * 0.7) * 0.07 + cos(vUv.x * 13.0 - uTime * 0.4) * 0.04;
                    float band = exp(-abs(vUv.y - (0.68 + wave)) * 18.0);
                    float band2 = exp(-abs(vUv.y - (0.58 - wave * 0.8)) * 22.0);
                    sky += srgbToLinear(vec3(0.15, 0.95, 0.65)) * band * 0.55;
                    sky += srgbToLinear(vec3(0.18, 0.65, 1.0)) * band2 * 0.26;
                } else if (uThemeMode == 2) {
                    vec2 grid = floor(vUv * vec2(140.0, 80.0));
                    float star = step(0.993, hash(grid));
                    float twinkle = 0.65 + 0.35 * sin(uTime * 3.0 + hash(grid) * 20.0);
                    sky += vec3(0.85, 0.92, 1.0) * star * twinkle * 0.9;
                    // Distant nebula band for depth behind orbital & throne silhouettes
                    float neb = sin(vUv.x * 4.5 + vUv.y * 3.0 + uTime * 0.04) * 0.5 + 0.5;
                    float nebMask = exp(-abs(vUv.y - 0.62) * 5.2);
                    sky += mix(topLin, rimLin, 0.55) * neb * nebMask * 0.22;
                } else if (uThemeMode == 3) {
                    vec2 sunPos = vec2(0.72, 0.58);
                    float d = length((vUv - sunPos) * vec2(1.77, 1.0));
                    float disc = 1.0 - smoothstep(0.08, 0.11, d);
                    float halo = exp(-d * 4.8) * 0.42;
                    float corona = exp(-abs(d - 0.17) * 28.0) * (0.14 + 0.06 * sin(uTime * 1.4));
                    sky += srgbToLinear(vec3(1.0, 0.76, 0.42)) * (disc * 1.45 + halo + corona);
                }

                // Atmospheric diagonal volumetric light shafts descending behind fighters
                if (uLightShaftStrength > 0.01) {
                    float diag = vUv.x * 1.18 + vUv.y * 0.62;
                    float beam1 = pow(max(0.0, sin(diag * 7.5 - uTime * 0.12)), 6.0);
                    float beam2 = pow(max(0.0, sin(diag * 12.0 + 1.9 + uTime * 0.08)), 8.0);
                    float beamVert = smoothstep(0.18, 0.85, vUv.y) * (1.0 - smoothstep(0.88, 1.0, vUv.y));
                    float beamHoriz = 1.0 - abs(vUv.x - 0.52) * 0.75;
                    float shaft = (beam1 * 0.65 + beam2 * 0.35) * beamVert * max(beamHoriz, 0.25);
                    vec3 shaftCol = mix(rimLin, vec3(1.0, 0.90, 0.78), 0.38);
                    sky += shaftCol * shaft * 0.18 * uLightShaftStrength * (1.0 - w * 0.35);
                }

                vec3 outCol = sky * uHdrEncodeScale;
                if (uHdrEncodeScale < 0.9) {
                    outCol = clamp(outCol, 0.0, 1.0);
                }
                fragColor = vec4(outCol, 1.0);
            }
        """
    }
}

class ParticleShader {
    val programId: Int
    val uMvpLoc: Int
    val uSizeLoc: Int
    val uCamRightLoc: Int
    val uCamUpLoc: Int
    val uHdrEncodeScaleLoc: Int

    init {
        programId = compileAndLink(VERTEX_SHADER, FRAGMENT_SHADER)
        uMvpLoc = GLES30.glGetUniformLocation(programId, "uMVP")
        uSizeLoc = GLES30.glGetUniformLocation(programId, "uBaseSize")
        uCamRightLoc = GLES30.glGetUniformLocation(programId, "uCamRight")
        uCamUpLoc = GLES30.glGetUniformLocation(programId, "uCamUp")
        uHdrEncodeScaleLoc = GLES30.glGetUniformLocation(programId, "uHdrEncodeScale")
    }

    fun use() { GLES30.glUseProgram(programId) }
    fun release() { GLES30.glDeleteProgram(programId) }

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
            layout(location = 0) in vec2 aQuadPos;
            layout(location = 1) in vec4 aInstPosScale;
            layout(location = 2) in vec4 aInstColorAlpha;
            layout(location = 3) in vec2 aInstDirStretch;
            uniform mat4 uMVP;
            uniform vec2 uBaseSize;
            uniform vec3 uCamRight;
            uniform vec3 uCamUp;
            out vec4 vColorAlpha;
            out vec2 vLocalUv;
            out float vIsStreak;
            void main() {
                vColorAlpha = aInstColorAlpha;
                vLocalUv = aQuadPos;
                float velLen = length(aInstDirStretch);
                vec3 worldPos;
                if (velLen > 0.001) {
                    vIsStreak = 1.0;
                    vec2 dirN = aInstDirStretch / velLen;
                    vec2 perpN = vec2(-dirN.y, dirN.x);
                    float stretch = clamp(1.0 + velLen * 12.5, 1.4, 5.2);
                    float baseR = max(uBaseSize.x, 0.032) * aInstPosScale.w;
                    vec2 offset2D = dirN * (aQuadPos.x * baseR * stretch)
                        + perpN * (aQuadPos.y * baseR * 0.48);
                    worldPos = aInstPosScale.xyz + uCamRight * offset2D.x + uCamUp * offset2D.y;
                } else {
                    vIsStreak = 0.0;
                    worldPos = aInstPosScale.xyz
                        + uCamRight * (aQuadPos.x * uBaseSize.x * aInstPosScale.w)
                        + uCamUp * (aQuadPos.y * uBaseSize.y * aInstPosScale.w);
                }
                gl_Position = uMVP * vec4(worldPos, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """#version 300 es
            precision mediump float;
            in vec4 vColorAlpha;
            in vec2 vLocalUv;
            in float vIsStreak;
            uniform float uHdrEncodeScale;
            out vec4 fragColor;
            void main() {
                float soft;
                float coreBoost = 1.0;
                if (vIsStreak > 0.5) {
                    // Tapered diamond-like spark streak with hotter front core
                    float distX = abs(vLocalUv.x);
                    float distY = abs(vLocalUv.y) * (1.0 + distX * 0.55);
                    float radial = distX * distX * 0.88 + distY * distY * 1.15;
                    soft = clamp(1.0 - radial, 0.0, 1.0);
                    soft = soft * soft;
                    coreBoost = 1.18 + 0.55 * clamp(vLocalUv.x * 0.5 + 0.5, 0.0, 1.0) * soft;
                } else {
                    float r2 = dot(vLocalUv, vLocalUv);
                    soft = clamp(1.0 - r2 * 0.90, 0.0, 1.0);
                    soft = soft * soft;
                }
                vec3 pxCol = max(vColorAlpha.rgb, vec3(0.0));
                vec3 linCol = pxCol * (pxCol * (pxCol * 0.305306011 + 0.682171111) + 0.012522878);
                vec3 outCol = linCol * soft * coreBoost * uHdrEncodeScale;
                if (uHdrEncodeScale < 0.9) {
                    outCol = clamp(outCol, 0.0, 1.0);
                }
                fragColor = vec4(outCol, vColorAlpha.a * soft);
            }
        """
    }
}

class BloomBlurShader {
    val programId: Int
    val uTexLoc: Int
    val uTexelStepLoc: Int

    init {
        programId = compileAndLink(VERTEX_SHADER, FRAGMENT_SHADER)
        uTexLoc = GLES30.glGetUniformLocation(programId, "uTexture")
        uTexelStepLoc = GLES30.glGetUniformLocation(programId, "uTexelStep")
    }

    fun use() { GLES30.glUseProgram(programId) }
    fun release() { GLES30.glDeleteProgram(programId) }

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
            layout(location = 0) in vec2 aPos;
            out vec2 vUv;
            void main() {
                vUv = aPos * 0.5 + 0.5;
                gl_Position = vec4(aPos, 0.0, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """#version 300 es
            precision mediump float;
            in vec2 vUv;
            uniform sampler2D uTexture;
            uniform vec2 uTexelStep;
            out vec4 fragColor;
            void main() {
                vec3 sum = texture(uTexture, vUv).rgb * 0.227027;
                sum += texture(uTexture, vUv + uTexelStep * 1.384615).rgb * 0.316216;
                sum += texture(uTexture, vUv - uTexelStep * 1.384615).rgb * 0.316216;
                sum += texture(uTexture, vUv + uTexelStep * 3.230769).rgb * 0.070270;
                sum += texture(uTexture, vUv - uTexelStep * 3.230769).rgb * 0.070270;
                fragColor = vec4(sum, 1.0);
            }
        """
    }
}

class BloomCompositeShader {
    val programId: Int
    val uSceneTexLoc: Int
    val uBloomTexLoc: Int
    val uBloomWideTexLoc: Int
    val uWideBloomWeightLoc: Int
    val uBloomStrengthLoc: Int
    val uVisualStyleLoc: Int
    val uPostFxPulseLoc: Int
    val uHdrDecodeScaleLoc: Int
    val uFxaaModeLoc: Int
    val uInvResolutionLoc: Int
    val uMotionBlurStrengthLoc: Int
    val uColorGradeFilterLoc: Int

    init {
        programId = compileAndLink(VERTEX_SHADER, FRAGMENT_SHADER)
        uSceneTexLoc = GLES30.glGetUniformLocation(programId, "uSceneTex")
        uBloomTexLoc = GLES30.glGetUniformLocation(programId, "uBloomTex")
        uBloomWideTexLoc = GLES30.glGetUniformLocation(programId, "uBloomWideTex")
        uWideBloomWeightLoc = GLES30.glGetUniformLocation(programId, "uWideBloomWeight")
        uBloomStrengthLoc = GLES30.glGetUniformLocation(programId, "uBloomStrength")
        uVisualStyleLoc = GLES30.glGetUniformLocation(programId, "uVisualStyle")
        uPostFxPulseLoc = GLES30.glGetUniformLocation(programId, "uPostFxPulse")
        uHdrDecodeScaleLoc = GLES30.glGetUniformLocation(programId, "uHdrDecodeScale")
        uFxaaModeLoc = GLES30.glGetUniformLocation(programId, "uFxaaMode")
        uInvResolutionLoc = GLES30.glGetUniformLocation(programId, "uInvResolution")
        uMotionBlurStrengthLoc = GLES30.glGetUniformLocation(programId, "uMotionBlurStrength")
        uColorGradeFilterLoc = GLES30.glGetUniformLocation(programId, "uColorGradeFilter")
    }

    fun use() { GLES30.glUseProgram(programId) }
    fun release() { GLES30.glDeleteProgram(programId) }

    companion object {
        private const val VERTEX_SHADER = """#version 300 es
            layout(location = 0) in vec2 aPos;
            out vec2 vUv;
            void main() {
                vUv = aPos * 0.5 + 0.5;
                gl_Position = vec4(aPos, 0.0, 1.0);
            }
        """

        private const val FRAGMENT_SHADER = """#version 300 es
            precision highp float;
            in vec2 vUv;
            uniform sampler2D uSceneTex;
            uniform sampler2D uBloomTex;
            uniform sampler2D uBloomWideTex;
            uniform float uWideBloomWeight;
            uniform float uBloomStrength;
            uniform int uVisualStyle;
            uniform float uPostFxPulse;
            uniform float uHdrDecodeScale;
            uniform int uFxaaMode;
            uniform vec2 uInvResolution;
            uniform float uMotionBlurStrength;
            uniform int uColorGradeFilter;
            out vec4 fragColor;

            vec3 acesFilm(vec3 x) {
                float a = 2.51;
                float b = 0.03;
                float c = 2.43;
                float d = 0.59;
                float e = 0.14;
                return clamp((x * (a * x + b)) / (x * (c * x + d) + e), 0.0, 1.0);
            }

            float luma(vec3 rgb) {
                return dot(rgb, vec3(0.299, 0.587, 0.114));
            }

            vec3 sampleFxaa(vec2 uv) {
                vec3 rgbM = texture(uSceneTex, uv).rgb;
                if (uFxaaMode <= 0) {
                    return rgbM;
                }
                vec2 px = uInvResolution;
                vec3 rgbNW = texture(uSceneTex, clamp(uv + vec2(-px.x, -px.y), 0.001, 0.999)).rgb;
                vec3 rgbNE = texture(uSceneTex, clamp(uv + vec2( px.x, -px.y), 0.001, 0.999)).rgb;
                vec3 rgbSW = texture(uSceneTex, clamp(uv + vec2(-px.x,  px.y), 0.001, 0.999)).rgb;
                vec3 rgbSE = texture(uSceneTex, clamp(uv + vec2( px.x,  px.y), 0.001, 0.999)).rgb;

                float lumaNW = luma(rgbNW);
                float lumaNE = luma(rgbNE);
                float lumaSW = luma(rgbSW);
                float lumaSE = luma(rgbSE);
                float lumaM  = luma(rgbM);

                float lumaMin = min(lumaM, min(min(lumaNW, lumaNE), min(lumaSW, lumaSE)));
                float lumaMax = max(lumaM, max(max(lumaNW, lumaNE), max(lumaSW, lumaSE)));
                float contrast = lumaMax - lumaMin;
                if (contrast < max(0.032, lumaMax * 0.10)) {
                    return rgbM;
                }

                if (uFxaaMode == 1) {
                    vec3 diagAvg = (rgbNW + rgbNE + rgbSW + rgbSE) * 0.25;
                    float blend = smoothstep(0.04, 0.28, contrast) * 0.45;
                    return mix(rgbM, diagAvg, blend);
                }

                vec2 dir;
                dir.x = -((lumaNW + lumaNE) - (lumaSW + lumaSE));
                dir.y =  ((lumaNW + lumaSW) - (lumaNE + lumaSE));
                float dirReduce = max((lumaNW + lumaNE + lumaSW + lumaSE) * 0.03125, 0.0078125);
                float rcpDirMin = 1.0 / (min(abs(dir.x), abs(dir.y)) + dirReduce);
                dir = clamp(dir * rcpDirMin, vec2(-5.5), vec2(5.5)) * px;

                vec3 rgbA = 0.5 * (
                    texture(uSceneTex, clamp(uv + dir * (1.0 / 3.0 - 0.5), 0.001, 0.999)).rgb +
                    texture(uSceneTex, clamp(uv + dir * (2.0 / 3.0 - 0.5), 0.001, 0.999)).rgb
                );
                vec3 rgbB = rgbA * 0.5 + 0.25 * (
                    texture(uSceneTex, clamp(uv + dir * -0.5, 0.001, 0.999)).rgb +
                    texture(uSceneTex, clamp(uv + dir *  0.5, 0.001, 0.999)).rgb
                );
                float lumaB = luma(rgbB);
                if (lumaB < lumaMin || lumaB > lumaMax) {
                    return rgbA;
                }
                return rgbB;
            }

            void main() {
                vec3 linearScene;
                vec2 centerDir = vUv - vec2(0.5);
                float blurAmt = clamp(uMotionBlurStrength, 0.0, 0.35);
                if (uPostFxPulse > 0.01) {
                    vec2 shift = centerDir * (uPostFxPulse * 0.018);
                    float r = texture(uSceneTex, clamp(vUv + shift, 0.001, 0.999)).r;
                    float g = texture(uSceneTex, vUv).g;
                    float b = texture(uSceneTex, clamp(vUv - shift, 0.001, 0.999)).b;
                    vec3 baseSample = vec3(r, g, b);
                    if (blurAmt > 0.01) {
                        vec3 acc = baseSample * 0.36;
                        acc += texture(uSceneTex, clamp(vUv - centerDir * (blurAmt * 0.08), 0.001, 0.999)).rgb * 0.24;
                        acc += texture(uSceneTex, clamp(vUv - centerDir * (blurAmt * 0.16), 0.001, 0.999)).rgb * 0.18;
                        acc += texture(uSceneTex, clamp(vUv - centerDir * (blurAmt * 0.25), 0.001, 0.999)).rgb * 0.13;
                        acc += texture(uSceneTex, clamp(vUv - centerDir * (blurAmt * 0.34), 0.001, 0.999)).rgb * 0.09;
                        linearScene = acc * uHdrDecodeScale;
                    } else {
                        vec3 radial = texture(uSceneTex, clamp(vUv - centerDir * (uPostFxPulse * 0.028), 0.001, 0.999)).rgb;
                        linearScene = mix(baseSample, radial, 0.35) * uHdrDecodeScale;
                    }
                } else if (blurAmt > 0.01) {
                    vec3 acc = sampleFxaa(vUv) * 0.42;
                    acc += texture(uSceneTex, clamp(vUv - centerDir * (blurAmt * 0.08), 0.001, 0.999)).rgb * 0.24;
                    acc += texture(uSceneTex, clamp(vUv - centerDir * (blurAmt * 0.17), 0.001, 0.999)).rgb * 0.18;
                    acc += texture(uSceneTex, clamp(vUv - centerDir * (blurAmt * 0.26), 0.001, 0.999)).rgb * 0.16;
                    linearScene = acc * uHdrDecodeScale;
                } else {
                    linearScene = sampleFxaa(vUv) * uHdrDecodeScale;
                }

                float styleBloom = uBloomStrength + uPostFxPulse * 0.48;
                float exposure = 1.18;
                if (uVisualStyle == 1) {
                    styleBloom *= 0.48;
                    exposure = 1.24;
                } else if (uVisualStyle == 2) {
                    styleBloom *= 1.18;
                    exposure = 1.26;
                }
                vec3 tightBloom = texture(uBloomTex, vUv).rgb;
                vec3 wideBloom = (uWideBloomWeight > 0.001) ? texture(uBloomWideTex, vUv).rgb : vec3(0.0);
                vec3 linearBloom = (tightBloom + wideBloom * uWideBloomWeight) * uHdrDecodeScale * styleBloom;
                vec3 hdr = (linearScene + linearBloom) * exposure;
                vec3 mapped = acesFilm(hdr);

                // Gentle filmic S-curve contrast keeping shadow detail and highlight roll-off restrained
                mapped = mix(mapped, smoothstep(0.0, 1.0, mapped), 0.14);

                // Cinema split-tone color grading tuned per VisualStyle (warm golden highs vs cool teal/blue shadows)
                float lum = luma(mapped);
                float shadowMask = 1.0 - smoothstep(0.0, 0.46, lum);
                float highlightMask = smoothstep(0.48, 1.0, lum);
                if (uVisualStyle == 0) {
                    mapped += vec3(-0.015, 0.005, 0.028) * shadowMask * 0.62;
                    mapped += vec3(0.028, 0.015, -0.010) * highlightMask * 0.62;
                } else if (uVisualStyle == 1) {
                    mapped += vec3(-0.006, 0.002, 0.016) * shadowMask * 0.42;
                    mapped += vec3(0.018, 0.012, -0.004) * highlightMask * 0.45;
                    mapped = mix(vec3(lum), mapped, 1.07);
                } else {
                    mapped = pow(max(mapped, vec3(0.0)), vec3(1.04));
                    mapped += vec3(-0.014, 0.008, 0.032) * shadowMask * 0.65;
                    mapped += vec3(0.030, 0.010, 0.022) * highlightMask * 0.50;
                }

                // Optional Photo Mode GPU color filter
                if (uColorGradeFilter == 1) {
                    // Noir
                    float g = luma(mapped);
                    mapped = vec3(smoothstep(0.02, 0.96, g));
                } else if (uColorGradeFilter == 2) {
                    // Warm Sunset
                    mapped *= vec3(1.12, 0.98, 0.84);
                } else if (uColorGradeFilter == 3) {
                    // Neon Cyber
                    mapped = mix(vec3(lum), mapped, 1.24) * vec3(0.92, 1.02, 1.12);
                } else if (uColorGradeFilter == 4) {
                    // Vintage Film
                    mapped = mix(vec3(lum), mapped * vec3(1.06, 1.01, 0.90), 0.82) + vec3(0.02, 0.015, 0.008);
                }

                // Subtle cinematic radial vignette that tightens on high-impact counters, EX bursts, and KO blows
                float radialDist = length(centerDir);
                float vignette = smoothstep(1.18, 0.42, radialDist);
                float impactTighten = clamp(uPostFxPulse * 0.16 + blurAmt * 0.22, 0.0, 0.24);
                float edgeDark = 0.88 - impactTighten;
                mapped *= (edgeDark + (1.0 - edgeDark) * vignette);

                // Subtle anti-banding dither removes 8-bit sky/fog gradient steps on dark obsidian stages
                float dither = (fract(52.9829189 * fract(dot(gl_FragCoord.xy, vec2(0.06711056, 0.00583715)))) - 0.5) / 255.0;
                vec3 m = clamp(mapped, 0.0, 1.0);
                vec3 s1 = sqrt(m);
                vec3 s2 = sqrt(s1);
                vec3 s3 = sqrt(s2);
                vec3 linToSrgb = 0.662002687 * s1 + 0.684122060 * s2 - 0.323583601 * s3 - 0.0225411470 * m;
                vec3 srgb = clamp(linToSrgb + vec3(dither), 0.0, 1.0);
                fragColor = vec4(srgb, 1.0);
            }
        """
    }
}

private fun compileAndLink(vertSrc: String, fragSrc: String): Int {
    val vert = compileShader(GLES30.GL_VERTEX_SHADER, vertSrc)
    val frag = compileShader(GLES30.GL_FRAGMENT_SHADER, fragSrc)
    val program = GLES30.glCreateProgram()
    GLES30.glAttachShader(program, vert)
    GLES30.glAttachShader(program, frag)
    GLES30.glLinkProgram(program)
    val status = IntArray(1)
    GLES30.glGetProgramiv(program, GLES30.GL_LINK_STATUS, status, 0)
    if (status[0] == 0) {
        val log = GLES30.glGetProgramInfoLog(program)
        Log.e(TAG, "Program link error: $log")
        GLES30.glDeleteProgram(program)
        throw RuntimeException("Shader link failed: $log")
    }
    GLES30.glDeleteShader(vert)
    GLES30.glDeleteShader(frag)
    return program
}

private fun compileShader(type: Int, src: String): Int {
    val shader = GLES30.glCreateShader(type)
    GLES30.glShaderSource(shader, src)
    GLES30.glCompileShader(shader)
    val status = IntArray(1)
    GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, status, 0)
    if (status[0] == 0) {
        val log = GLES30.glGetShaderInfoLog(shader)
        Log.e(TAG, "Shader compile error: $log")
        GLES30.glDeleteShader(shader)
        throw RuntimeException("Shader compile failed: $log")
    }
    return shader
}
