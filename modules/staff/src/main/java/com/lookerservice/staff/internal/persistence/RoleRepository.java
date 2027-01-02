package com.lookerservice.staff.internal.persistence;

import static com.lookerservice.staff.internal.persistence.db.Tables.PERMISSION;
import static com.lookerservice.staff.internal.persistence.db.Tables.ROLE;
import static com.lookerservice.staff.internal.persistence.db.Tables.STAFF_ROLE;

import java.time.OffsetDateTime;
import java.util.Collection;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.TreeSet;
import java.util.UUID;

import org.jooq.Condition;
import org.jooq.DSLContext;
import org.jooq.impl.DSL;
import org.springframework.stereotype.Repository;

import com.lookerservice.staff.internal.domain.Role;

@Repository
public class RoleRepository {

	private final DSLContext db;

	public RoleRepository(DSLContext db) {
		this.db = db;
	}

	public List<Role> findAll() {
		return fetch(DSL.noCondition());
	}

	public Optional<Role> find(UUID id) {
		return fetch(ROLE.ID.eq(id)).stream().findFirst();
	}

	public List<Role> find(Collection<UUID> ids) {
		return fetch(ROLE.ID.in(ids));
	}

	public List<Role> findByStaff(UUID staffId) {
		return fetch(ROLE.ID.in(DSL.select(STAFF_ROLE.ROLE_ID).from(STAFF_ROLE).where(STAFF_ROLE.STAFF_ID.eq(staffId))));
	}

	public Role findSuperAdmin() {
		return fetch(ROLE.ALL_PERMISSIONS.isTrue()).getFirst();
	}

	/** The role IDs of everyone who has a role. */
	public Map<UUID, List<UUID>> findIdsByStaff() {
		return db.selectFrom(STAFF_ROLE).fetchGroups(STAFF_ROLE.STAFF_ID, STAFF_ROLE.ROLE_ID);
	}

	public Optional<UUID> findIdByName(String name) {
		return db.select(ROLE.ID).from(ROLE).where(ROLE.NAME.equalIgnoreCase(name)).fetchOptional(ROLE.ID);
	}

	public boolean isUsed(UUID id) {
		return db.fetchExists(STAFF_ROLE, STAFF_ROLE.ROLE_ID.eq(id));
	}

	/** Makes other changes to this role wait. */
	public void lock(UUID id) {
		db.select(ROLE.ID).from(ROLE).where(ROLE.ID.eq(id)).forUpdate().fetch();
	}

	public Role add(String name, Set<String> permissions) {
		var id = db.insertInto(ROLE).set(ROLE.NAME, name).returning().fetchSingle(ROLE.ID);
		addPermissions(id, permissions);
		return new Role(id, name, false, permissions);
	}

	public void change(UUID id, String name, Set<String> permissions) {
		db.update(ROLE).set(ROLE.NAME, name).set(ROLE.UPDATED_AT, OffsetDateTime.now()).where(ROLE.ID.eq(id)).execute();
		db.deleteFrom(PERMISSION).where(PERMISSION.ROLE_ID.eq(id)).execute();
		addPermissions(id, permissions);
	}

	public void delete(UUID id) {
		db.deleteFrom(ROLE).where(ROLE.ID.eq(id)).execute();
	}

	public void give(UUID staffId, Collection<Role> roles) {
		db.deleteFrom(STAFF_ROLE).where(STAFF_ROLE.STAFF_ID.eq(staffId)).execute();
		for (var role : roles) {
			db.insertInto(STAFF_ROLE).set(STAFF_ROLE.STAFF_ID, staffId).set(STAFF_ROLE.ROLE_ID, role.id()).execute();
		}
	}

	private void addPermissions(UUID roleId, Set<String> codes) {
		for (var code : codes) {
			db.insertInto(PERMISSION).set(PERMISSION.ROLE_ID, roleId).set(PERMISSION.CODE, code).execute();
		}
	}

	private List<Role> fetch(Condition which) {
		var permissions = db.selectFrom(PERMISSION).fetchGroups(PERMISSION.ROLE_ID, PERMISSION.CODE);
		return db.selectFrom(ROLE).where(which).orderBy(ROLE.NAME)
				.fetch(row -> new Role(row.getId(), row.getName(), row.getAllPermissions(),
						new TreeSet<>(permissions.getOrDefault(row.getId(), List.of()))));
	}

}
