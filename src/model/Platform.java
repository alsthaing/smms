package model;

import java.io.Serializable;
import java.util.Objects;

/**
 * Represents a supported social media platform within the
 * Social Media Management System (SMMS).
 *
 * <p>Maintained dynamically inside a {@code LinkedList<Platform>} in
 * {@link PostRepository} to support adding/removing platforms and
 * populating dropdown selectors across the user interface.</p>
 */
public class Platform implements Serializable {

    private static final long serialVersionUID = 1L;

    private String name;
    private String category;
    private int maxCaptionLength;

    /**
     * Constructs a Platform with default category and caption limit.
     *
     * @param name Platform display name (e.g., "Instagram")
     */
    public Platform(String name) {
        this(name, "Social Network", 2200);
    }

    /**
     * Constructs a Platform with full metadata.
     *
     * @param name             Platform display name
     * @param category         Platform category or audience focus
     * @param maxCaptionLength Recommended maximum caption length in characters
     */
    public Platform(String name, String category, int maxCaptionLength) {
        this.name = name != null ? name.trim() : "";
        this.category = (category != null && !category.trim().isEmpty())
                ? category.trim()
                : "Social Network";
        this.maxCaptionLength = maxCaptionLength > 0 ? maxCaptionLength : 2200;
    }

    public String getName() {
        return name;
    }

    public void setName(String name) {
        this.name = name != null ? name.trim() : "";
    }

    public String getCategory() {
        return category;
    }

    public void setCategory(String category) {
        this.category = category != null ? category.trim() : "Social Network";
    }

    public int getMaxCaptionLength() {
        return maxCaptionLength;
    }

    public void setMaxCaptionLength(int maxCaptionLength) {
        if (maxCaptionLength > 0) {
            this.maxCaptionLength = maxCaptionLength;
        }
    }

    /**
     * Case-insensitive name comparison used to prevent duplicate platforms.
     *
     * @param candidateName Name to check against this platform
     * @return true if names match ignoring case and surrounding whitespace
     */
    public boolean matchesName(String candidateName) {
        if (candidateName == null) {
            return false;
        }
        return this.name.equalsIgnoreCase(candidateName.trim());
    }

    @Override
    public boolean equals(Object obj) {
        if (this == obj) {
            return true;
        }
        if (!(obj instanceof Platform)) {
            return false;
        }
        Platform other = (Platform) obj;
        return this.name.equalsIgnoreCase(other.name);
    }

    @Override
    public int hashCode() {
        return Objects.hash(name.toLowerCase());
    }

    @Override
    public String toString() {
        return name;
    }
}
