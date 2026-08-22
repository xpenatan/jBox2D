package com.github.xpenatan.box2d.sample.shared.samples;

import java.util.ArrayList;

/** Matches the Box2D sample runner's straight-line SVG path parser. */
final class SampleSvgPath {
    private SampleSvgPath() {
    }

    static float[] parse(String path, float offsetX, float offsetY, float scale) {
        ArrayList<Float> points = new ArrayList<Float>(128);
        int[] cursor = {0};
        char command = 0;
        float currentX = 0.0f;
        float currentY = 0.0f;
        while(true) {
            skipSeparators(path, cursor);
            if(cursor[0] >= path.length()) break;
            char c = path.charAt(cursor[0]);
            if(isCommand(c)) {
                command = c;
                cursor[0]++;
                if(command == 'z' || command == 'Z') break;
                continue;
            }

            float first = readNumber(path, cursor);
            if(command == 'M' || command == 'L' || command == 'm' || command == 'l') {
                float second = readNumber(path, cursor);
                if(command == 'M' || command == 'L') {
                    currentX = first;
                    currentY = second;
                }
                else {
                    currentX += first;
                    currentY += second;
                }
            }
            else if(command == 'H') currentX = first;
            else if(command == 'h') currentX += first;
            else if(command == 'V') currentY = first;
            else if(command == 'v') currentY += first;
            else throw new IllegalArgumentException("Unsupported SVG path command: " + command);

            points.add(scale * (currentX + offsetX));
            points.add(-scale * (currentY + offsetY));
        }

        float[] result = new float[points.size()];
        for(int i = 0; i < result.length; i++) result[i] = points.get(i);
        return result;
    }

    private static boolean isCommand(char c) {
        return c == 'M' || c == 'L' || c == 'H' || c == 'V' || c == 'm' || c == 'l'
                || c == 'h' || c == 'v' || c == 'z' || c == 'Z';
    }

    private static void skipSeparators(String value, int[] cursor) {
        while(cursor[0] < value.length()) {
            char c = value.charAt(cursor[0]);
            if(Character.isWhitespace(c) || c == ',') cursor[0]++;
            else break;
        }
    }

    private static float readNumber(String value, int[] cursor) {
        skipSeparators(value, cursor);
        int start = cursor[0];
        while(cursor[0] < value.length()) {
            char c = value.charAt(cursor[0]);
            if((c >= '0' && c <= '9') || c == '.' || c == 'e' || c == 'E'
                    || ((c == '-' || c == '+') && (cursor[0] == start
                    || value.charAt(cursor[0] - 1) == 'e' || value.charAt(cursor[0] - 1) == 'E'))) {
                cursor[0]++;
            }
            else break;
        }
        if(start == cursor[0]) throw new IllegalArgumentException("Expected SVG number at " + start);
        return Float.parseFloat(value.substring(start, cursor[0]));
    }
}
