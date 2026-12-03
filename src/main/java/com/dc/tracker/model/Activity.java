package com.dc.tracker.model;

import java.time.LocalDate;

/**
 * One row of the "Activities" sheet: a dated event such as a deployment or change window.
 * {@code pmo} marks a PMO activity (not tied to a system). {@code project} holds a project name (blank when not linked) so it is easy to type in Excel.
 */
public record Activity(
        String id,
        LocalDate date,
        String system,
        String title,
        String project,
        String notes,
        String createdBy,
        boolean pmo) {

    public Activity withProject(String newProject) {
        return new Activity(id, date, system, title, newProject, notes, createdBy, pmo);
    }
}
