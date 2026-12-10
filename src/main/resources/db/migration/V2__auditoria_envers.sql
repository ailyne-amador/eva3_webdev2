-- Esquema generado por Hibernate Envers.
create sequence revinfo_seq start with 1 increment by 50;
create table empresas_aud (rev integer not null, revtype smallint, id bigint not null, rut varchar(12), telefono varchar(20), correo varchar(120), nombre varchar(150), direccion varchar(250), primary key (rev, id));
create table estudiantes_aud (rev integer not null, revtype smallint, id bigint not null, usuario_id bigint, curso varchar(10) check ((curso in ('CUARTO_A','CUARTO_B','CUARTO_C'))), rut varchar(12), carrera varchar(100), correo varchar(120), nombre_completo varchar(150), primary key (rev, id));
create table practicas_aud (fecha_inicio date, fecha_termino date, rev integer not null, revtype smallint, id bigint not null, empresa_id bigint, estudiante_id bigint, profesor_supervisor_id bigint, jefe_telefono varchar(20), jefe_nombre varchar(150), descripcion_actividades varchar(2000), primary key (rev, id));
create table profesores_aud (rev integer not null, revtype smallint, id bigint not null, usuario_id bigint, rut varchar(12), telefono varchar(20), correo varchar(120), nombre_completo varchar(150), primary key (rev, id));
create table revinfo (id integer not null, timestamp bigint not null, usuario varchar(120) not null, primary key (id));
create table usuarios_aud (activo boolean, rev integer not null, revtype smallint, id bigint not null, rol varchar(20) check ((rol in ('ESTUDIANTE','PROFESOR'))), username varchar(120), primary key (rev, id));
alter table if exists empresas_aud add constraint FKa33ybltqranp6asisq381hidc foreign key (rev) references revinfo;
alter table if exists estudiantes_aud add constraint FKfte3jv55doir1ed4nw5nvijf6 foreign key (rev) references revinfo;
alter table if exists practicas_aud add constraint FKfxyeue5xlflnnvvo4pv5qpjkh foreign key (rev) references revinfo;
alter table if exists profesores_aud add constraint FK2k25kgn579imqqpqrq0kyscg2 foreign key (rev) references revinfo;
alter table if exists usuarios_aud add constraint FKn9o74udlh4qxjv04akbysl83b foreign key (rev) references revinfo;
