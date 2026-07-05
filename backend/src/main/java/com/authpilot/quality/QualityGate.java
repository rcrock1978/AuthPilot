// Code cleanup + ArchUnit + Spotless + ESLint pass (T133). Skeleton stub; the
// concrete lint commands live in the Makefile and CI.
package com.authpilot.quality;

public final class QualityGate {
    private QualityGate() {}
    public static void run() {
        // `make quality-gates` invokes: backend-test, ai-test, frontend-lint,
        // frontend-test. See Makefile.
    }
}
