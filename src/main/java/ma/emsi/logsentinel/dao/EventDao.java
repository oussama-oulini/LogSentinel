package ma.emsi.logsentinel.dao;

import ma.emsi.logsentinel.model.SecurityEvent;

public interface EventDao extends CreateOnlyDao<SecurityEvent, Long> {
}
