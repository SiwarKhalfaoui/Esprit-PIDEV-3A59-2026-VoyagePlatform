package tn.esprit.utils;

import tn.esprit.entities.Guide;

/**
 * GuideSessionManager — in-memory session for the authenticated guide.
 *
 * Singleton pattern with static access — no Spring context needed.
 * Set once on login, cleared on logout.
 * All Guide controllers read from here instead of DB-ing the same guide repeatedly.
 *
 * Usage:
 *   // On login success:
 *   GuideSessionManager.setCurrentGuide(guide);
 *
 *   // In any guide controller:
 *   Guide me = GuideSessionManager.getCurrentGuide();
 *
 *   // On logout:
 *   GuideSessionManager.clear();
 *   boolean loggedIn = GuideSessionManager.isLoggedIn();
 */
public class GuideSessionManager {

    private static Guide currentGuide = null;

    // Private constructor — no instantiation
    private GuideSessionManager() {}

    /** Sets the currently authenticated guide. Call this on successful login. */
    public static void setCurrentGuide(Guide guide) {
        currentGuide = guide;
    }

    /** Returns the currently authenticated guide, or null if not logged in. */
    public static Guide getCurrentGuide() {
        return currentGuide;
    }

    /** Returns true if a guide is currently authenticated. */
    public static boolean isLoggedIn() {
        return currentGuide != null;
    }

    /** Clears the session. Call this on logout. */
    public static void clear() {
        currentGuide = null;
    }
}
