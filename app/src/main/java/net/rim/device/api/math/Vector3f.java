/*
 * This file is part of codloader, a compatibility layer for running
 * BlackBerry OS 7 .cod applications on the JVM.
 *
 * This program is free software: you can redistribute it and/or modify it
 * under the terms of the GNU General Public License as published by the
 * Free Software Foundation, either version 3 of the License, or (at your
 * option) any later version.
 *
 * This program is distributed in the hope that it will be useful, but
 * WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE. See the GNU General
 * Public License for more details: <https://www.gnu.org/licenses/>.
 */

package net.rim.device.api.math;

public class Vector3f {
    public float x, y, z;

    public Vector3f() {}

    public Vector3f(float x, float y, float z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public Vector3f(float[] array, int offset) {
        set(array, offset);
    }

    public Vector3f(Vector3f v) {
        set(v);
    }

    /** Constructs the vector from p1 to p2 (p2 - p1). */
    public Vector3f(Vector3f p1, Vector3f p2) {
        set(p1, p2);
    }

    public void set(float x, float y, float z) {
        this.x = x;
        this.y = y;
        this.z = z;
    }

    public void set(float[] array, int offset) {
        this.x = array[offset];
        this.y = array[offset + 1];
        this.z = array[offset + 2];
    }

    /** Sets this vector to the vector from p1 to p2 (p2 - p1). */
    public void set(Vector3f p1, Vector3f p2) {
        this.x = p2.x - p1.x;
        this.y = p2.y - p1.y;
        this.z = p2.z - p1.z;
    }

    public void set(Vector3f v) {
        this.x = v.x;
        this.y = v.y;
        this.z = v.z;
    }

    public void add(Vector3f v) {
        x += v.x;
        y += v.y;
        z += v.z;
    }

    public static void add(Vector3f v1, Vector3f v2, Vector3f dst) {
        dst.set(v1.x + v2.x, v1.y + v2.y, v1.z + v2.z);
    }

    public void subtract(Vector3f v) {
        x -= v.x;
        y -= v.y;
        z -= v.z;
    }

    public static void subtract(Vector3f v1, Vector3f v2, Vector3f dst) {
        dst.set(v1.x - v2.x, v1.y - v2.y, v1.z - v2.z);
    }

    public void cross(Vector3f v) {
        cross(this, v, this);
    }

    public static void cross(Vector3f v1, Vector3f v2, Vector3f dst) {
        dst.set(v1.y * v2.z - v1.z * v2.y,
                v1.z * v2.x - v1.x * v2.z,
                v1.x * v2.y - v1.y * v2.x);
    }

    public void negate() {
        x = -x;
        y = -y;
        z = -z;
    }

    public void scale(float s) {
        x *= s;
        y *= s;
        z *= s;
    }

    public float length() {
        return (float) Math.sqrt((double) (x * x + y * y + z * z));
    }

    public float lengthSquared() {
        return x * x + y * y + z * z;
    }

    public float dot(Vector3f v) {
        return x * v.x + y * v.y + z * v.z;
    }

    public static float dot(Vector3f v1, Vector3f v2) {
        return v1.x * v2.x + v1.y * v2.y + v1.z * v2.z;
    }

    /** Angle (in radians) between the two vectors. */
    public static float angle(Vector3f v1, Vector3f v2) {
        double denom = (double) v1.length() * (double) v2.length();
        if (denom == 0.0) return 0f;
        double c = dot(v1, v2) / denom;
        if (c > 1.0) c = 1.0;
        if (c < -1.0) c = -1.0;
        return (float) Math.acos(c);
    }

    public float distance(Vector3f v) {
        return (float) Math.sqrt((double) distanceSquared(v));
    }

    public float distanceSquared(Vector3f v) {
        float dx = x - v.x, dy = y - v.y, dz = z - v.z;
        return dx * dx + dy * dy + dz * dz;
    }

    public void normalize() {
        float len = length();
        if (len != 0f) {
            x /= len;
            y /= len;
            z /= len;
        }
    }

    public void normalize(Vector3f dst) {
        dst.set(this);
        dst.normalize();
    }

    public boolean equals(Vector3f v) {
        return v != null && x == v.x && y == v.y && z == v.z;
    }

    public boolean equals(Object obj) {
        return obj instanceof Vector3f && equals((Vector3f) obj);
    }

    public int hashCode() {
        return Float.floatToIntBits(x) ^ (Float.floatToIntBits(y) * 31) ^ (Float.floatToIntBits(z) * 131);
    }

    public String toString() {
        return x + ", " + y + ", " + z;
    }
}
