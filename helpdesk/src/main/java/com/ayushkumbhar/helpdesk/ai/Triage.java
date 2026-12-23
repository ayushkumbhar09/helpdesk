package com.ayushkumbhar.helpdesk.ai;

import com.ayushkumbhar.helpdesk.entity.Priority;

/** The model's answer, already checked against the allowed values for priority. */
public record Triage(String category, Priority priority, String reply) {
}
