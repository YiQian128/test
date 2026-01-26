-- V3__wordbook_dict_and_user_word_state.sql
-- 作用：引入词书与词典数据模型，并建立用户单词状态（M3）。
-- 包含：wordbook（词书）、dict_word（词典单词）、user_word_state（用户对单词的学习状态）。
-- 说明：user_word_state 以 (user_id, word_id) 唯一，作为 M4 学习与排队的底座。
-- ------------------------------------------------------------
-- 表：wordbook
-- 词书：逻辑分组与学习上下文；user_settings.current_wordbook_id 引用该表。
-- ------------------------------------------------------------
CREATE TABLE wordbook (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,
    code VARCHAR(64) NOT NULL,
    name VARCHAR(128) NOT NULL,
    level VARCHAR(32) NULL,
    description VARCHAR(255) NULL,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uk_wordbook_code (code)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


INSERT INTO wordbook (id, code, name, level, description)
VALUES
  (1, 'CET4_SAMPLE', 'CET-4 样例词书（开发用）', 'CET4', '仅用于 M3/M4 阶段联调的样例数据，可替换为真实词库'),
  (2, 'CET6_SAMPLE', 'CET-6 样例词书（开发用）', 'CET6', '仅用于联调演示的第二本词书');


-- ------------------------------------------------------------
-- 表：dict_word
-- 词典单词：词条主体；与词书通过 wordbook_id 关联。
-- ------------------------------------------------------------
CREATE TABLE dict_word (
    word_id BIGINT PRIMARY KEY AUTO_INCREMENT,

    wordbook_id BIGINT NOT NULL,
    seq_no INT NOT NULL,

    word VARCHAR(128) NOT NULL,
    level VARCHAR(32) NULL,

    phonetic_uk VARCHAR(128) NULL,
    phonetic_us VARCHAR(128) NULL,
    audio_uk VARCHAR(512) NULL,
    audio_us VARCHAR(512) NULL,

    core_meaning TEXT NULL,
    exam_meaning MEDIUMTEXT NULL,
    full_meaning MEDIUMTEXT NULL,

    morpheme TEXT NULL,
    etymology_story MEDIUMTEXT NULL,

    exam_frequency VARCHAR(64) NULL,
    exam_examples MEDIUMTEXT NULL,
    extra_examples MEDIUMTEXT NULL,

    inflections TEXT NULL,
    deriv_syn_ant MEDIUMTEXT NULL,
    collocations MEDIUMTEXT NULL,

    exam_context_data TEXT NULL,
    exam_inflection_data TEXT NULL,
    exam_collocation_data TEXT NULL,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uk_dict_wordbook_word (wordbook_id, word),
    INDEX idx_dict_wordbook_seq (wordbook_id, seq_no),
    CONSTRAINT fk_dict_wordbook FOREIGN KEY (wordbook_id) REFERENCES wordbook(id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


INSERT INTO dict_word (
  wordbook_id, seq_no, word, level,
  phonetic_uk, phonetic_us, audio_uk, audio_us,
  core_meaning, exam_meaning, full_meaning,
  morpheme, etymology_story,
  exam_frequency, exam_examples, extra_examples,
  inflections, deriv_syn_ant, collocations,
  exam_context_data, exam_inflection_data, exam_collocation_data
) VALUES
  (1, 1, 'abandon', 'CET4', '[əˈbændən]', '[əˈbændən]', NULL, NULL, '放弃；抛弃', 'v. 放弃；n. 放任', 'v. to leave behind or give up', 'a-band-on', NULL, 'High', 'He decided to abandon the plan.', NULL, 'abandons;abandoned;abandoning', 'give up / forsake', 'abandon hope', NULL, NULL, NULL),
  (1, 2, 'benefit', 'CET4', '[ˈbenɪfɪt]', '[ˈbenəfɪt]', NULL, NULL, '好处；受益', 'n. 益处；v. 使受益', 'n. advantage; v. to help', 'bene-fit', NULL, 'High', 'Exercise benefits your health.', NULL, 'benefits;benefited;benefiting', 'advantage / profit', 'benefit from', NULL, NULL, NULL),
  (1, 3, 'candidate', 'CET4', '[ˈkændɪdeɪt]', '[ˈkændɪdeɪt]', NULL, NULL, '候选人', 'n. 候选人', 'n. a person who applies for a job or is nominated', 'candi-date', NULL, 'Mid', 'She is a candidate for the position.', NULL, 'candidates', 'applicant / nominee', 'job candidate', NULL, NULL, NULL),
  (1, 4, 'deliver', 'CET4', '[dɪˈlɪvə(r)]', '[dɪˈlɪvər]', NULL, NULL, '递送；发表', 'v. 递送；发表（演讲）', 'v. to bring and hand over; to give a speech', 'de-liver', NULL, 'High', 'The company delivers packages daily.', NULL, 'delivers;delivered;delivering', 'provide / hand over', 'deliver a speech', NULL, NULL, NULL),
  (1, 5, 'efficient', 'CET4', '[ɪˈfɪʃnt]', '[ɪˈfɪʃnt]', NULL, NULL, '高效的', 'adj. 高效的', 'adj. working well without wasting time or energy', 'ef-ficient', NULL, 'High', 'An efficient method saves time.', NULL, 'more efficient;most efficient', 'effective', 'efficient system', NULL, NULL, NULL),

  (2, 1, 'consequently', 'CET6', '[ˈkɒnsɪkwəntli]', '[ˈkɑːnsɪkwəntli]', NULL, NULL, '因此；所以', 'adv. 因此；所以', 'adv. as a result', 'con-se-quent-ly', NULL, 'Mid', 'He was injured and consequently missed the game.', NULL, NULL, 'as a result', 'consequently, ...', NULL, NULL, NULL),
  (2, 2, 'deteriorate', 'CET6', '[dɪˈtɪːriəreɪt]', '[dɪˈtɪːriəreɪt]', NULL, NULL, '恶化', 'v. 恶化', 'v. to become worse', 'de-te-rio-rate', NULL, 'Mid', 'His condition began to deteriorate.', NULL, 'deteriorates;deteriorated;deteriorating', 'worsen', 'deteriorate rapidly', NULL, NULL, NULL),
  (2, 3, 'inevitable', 'CET6', '[ɪnˈevɪtəbl]', '[ɪnˈevɪtəbl]', NULL, NULL, '不可避免的', 'adj. 不可避免的', 'adj. certain to happen', 'in-evit-able', NULL, 'High', 'Change is inevitable.', NULL, NULL, 'unavoidable', 'inevitable result', NULL, NULL, NULL);


-- ------------------------------------------------------------
-- 表：user_word_state
-- 用户单词状态：记录学习阶段与到期时间；M4 学习流程以此为底座。
-- ------------------------------------------------------------
CREATE TABLE user_word_state (
    id BIGINT PRIMARY KEY AUTO_INCREMENT,

    user_id BIGINT NOT NULL,
    word_id BIGINT NOT NULL,


    status VARCHAR(16) NOT NULL DEFAULT 'NEW',

    note MEDIUMTEXT NULL,


    fsrs_state TEXT NULL,

    due_at DATETIME NULL,
    last_grade TINYINT NULL,
    last_reviewed_at DATETIME NULL,
    learned_at DATETIME NULL,

    created_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP,
    updated_at DATETIME NOT NULL DEFAULT CURRENT_TIMESTAMP ON UPDATE CURRENT_TIMESTAMP,

    UNIQUE KEY uk_user_word (user_id, word_id),
    INDEX idx_user_word_status_due (user_id, status, due_at),
    INDEX idx_user_word_user (user_id),
    INDEX idx_user_word_word (word_id),

    CONSTRAINT fk_user_word_user FOREIGN KEY (user_id) REFERENCES sys_user(id),
    CONSTRAINT fk_user_word_word FOREIGN KEY (word_id) REFERENCES dict_word(word_id)
) ENGINE=InnoDB DEFAULT CHARSET=utf8mb4;


ALTER TABLE user_settings
    ADD COLUMN current_wordbook_id BIGINT NOT NULL DEFAULT 1 AFTER user_id;

ALTER TABLE user_settings
    ADD CONSTRAINT fk_settings_wordbook FOREIGN KEY (current_wordbook_id) REFERENCES wordbook(id);

INSERT INTO dict_word (wordbook_id, seq_no, word, level, core_meaning) VALUES
  (1, 6, 'sample_word_001', 'CET4', '样例释义 001'),
  (1, 7, 'sample_word_002', 'CET4', '样例释义 002'),
  (1, 8, 'sample_word_003', 'CET4', '样例释义 003'),
  (1, 9, 'sample_word_004', 'CET4', '样例释义 004'),
  (1, 10, 'sample_word_005', 'CET4', '样例释义 005'),
  (1, 11, 'sample_word_006', 'CET4', '样例释义 006'),
  (1, 12, 'sample_word_007', 'CET4', '样例释义 007'),
  (1, 13, 'sample_word_008', 'CET4', '样例释义 008'),
  (1, 14, 'sample_word_009', 'CET4', '样例释义 009'),
  (1, 15, 'sample_word_010', 'CET4', '样例释义 010'),
  (1, 16, 'sample_word_011', 'CET4', '样例释义 011'),
  (1, 17, 'sample_word_012', 'CET4', '样例释义 012'),
  (1, 18, 'sample_word_013', 'CET4', '样例释义 013'),
  (1, 19, 'sample_word_014', 'CET4', '样例释义 014'),
  (1, 20, 'sample_word_015', 'CET4', '样例释义 015'),
  (1, 21, 'sample_word_016', 'CET4', '样例释义 016'),
  (1, 22, 'sample_word_017', 'CET4', '样例释义 017'),
  (1, 23, 'sample_word_018', 'CET4', '样例释义 018'),
  (1, 24, 'sample_word_019', 'CET4', '样例释义 019'),
  (1, 25, 'sample_word_020', 'CET4', '样例释义 020'),
  (1, 26, 'sample_word_021', 'CET4', '样例释义 021'),
  (1, 27, 'sample_word_022', 'CET4', '样例释义 022'),
  (1, 28, 'sample_word_023', 'CET4', '样例释义 023'),
  (1, 29, 'sample_word_024', 'CET4', '样例释义 024'),
  (1, 30, 'sample_word_025', 'CET4', '样例释义 025'),
  (1, 31, 'sample_word_026', 'CET4', '样例释义 026'),
  (1, 32, 'sample_word_027', 'CET4', '样例释义 027'),
  (1, 33, 'sample_word_028', 'CET4', '样例释义 028'),
  (1, 34, 'sample_word_029', 'CET4', '样例释义 029'),
  (1, 35, 'sample_word_030', 'CET4', '样例释义 030'),
  (1, 36, 'sample_word_031', 'CET4', '样例释义 031'),
  (1, 37, 'sample_word_032', 'CET4', '样例释义 032'),
  (1, 38, 'sample_word_033', 'CET4', '样例释义 033'),
  (1, 39, 'sample_word_034', 'CET4', '样例释义 034'),
  (1, 40, 'sample_word_035', 'CET4', '样例释义 035'),
  (1, 41, 'sample_word_036', 'CET4', '样例释义 036'),
  (1, 42, 'sample_word_037', 'CET4', '样例释义 037'),
  (1, 43, 'sample_word_038', 'CET4', '样例释义 038'),
  (1, 44, 'sample_word_039', 'CET4', '样例释义 039'),
  (1, 45, 'sample_word_040', 'CET4', '样例释义 040'),
  (1, 46, 'sample_word_041', 'CET4', '样例释义 041'),
  (1, 47, 'sample_word_042', 'CET4', '样例释义 042'),
  (1, 48, 'sample_word_043', 'CET4', '样例释义 043'),
  (1, 49, 'sample_word_044', 'CET4', '样例释义 044'),
  (1, 50, 'sample_word_045', 'CET4', '样例释义 045'),
  (1, 51, 'sample_word_046', 'CET4', '样例释义 046'),
  (1, 52, 'sample_word_047', 'CET4', '样例释义 047'),
  (1, 53, 'sample_word_048', 'CET4', '样例释义 048'),
  (1, 54, 'sample_word_049', 'CET4', '样例释义 049'),
  (1, 55, 'sample_word_050', 'CET4', '样例释义 050'),
  (1, 56, 'sample_word_051', 'CET4', '样例释义 051'),
  (1, 57, 'sample_word_052', 'CET4', '样例释义 052'),
  (1, 58, 'sample_word_053', 'CET4', '样例释义 053'),
  (1, 59, 'sample_word_054', 'CET4', '样例释义 054'),
  (1, 60, 'sample_word_055', 'CET4', '样例释义 055'),
  (1, 61, 'sample_word_056', 'CET4', '样例释义 056'),
  (1, 62, 'sample_word_057', 'CET4', '样例释义 057'),
  (1, 63, 'sample_word_058', 'CET4', '样例释义 058'),
  (1, 64, 'sample_word_059', 'CET4', '样例释义 059'),
  (1, 65, 'sample_word_060', 'CET4', '样例释义 060'),
  (1, 66, 'sample_word_061', 'CET4', '样例释义 061'),
  (1, 67, 'sample_word_062', 'CET4', '样例释义 062'),
  (1, 68, 'sample_word_063', 'CET4', '样例释义 063'),
  (1, 69, 'sample_word_064', 'CET4', '样例释义 064'),
  (1, 70, 'sample_word_065', 'CET4', '样例释义 065'),
  (1, 71, 'sample_word_066', 'CET4', '样例释义 066'),
  (1, 72, 'sample_word_067', 'CET4', '样例释义 067'),
  (1, 73, 'sample_word_068', 'CET4', '样例释义 068'),
  (1, 74, 'sample_word_069', 'CET4', '样例释义 069'),
  (1, 75, 'sample_word_070', 'CET4', '样例释义 070'),
  (1, 76, 'sample_word_071', 'CET4', '样例释义 071'),
  (1, 77, 'sample_word_072', 'CET4', '样例释义 072'),
  (1, 78, 'sample_word_073', 'CET4', '样例释义 073'),
  (1, 79, 'sample_word_074', 'CET4', '样例释义 074'),
  (1, 80, 'sample_word_075', 'CET4', '样例释义 075'),
  (1, 81, 'sample_word_076', 'CET4', '样例释义 076'),
  (1, 82, 'sample_word_077', 'CET4', '样例释义 077'),
  (1, 83, 'sample_word_078', 'CET4', '样例释义 078'),
  (1, 84, 'sample_word_079', 'CET4', '样例释义 079'),
  (1, 85, 'sample_word_080', 'CET4', '样例释义 080'),
  (1, 86, 'sample_word_081', 'CET4', '样例释义 081'),
  (1, 87, 'sample_word_082', 'CET4', '样例释义 082'),
  (1, 88, 'sample_word_083', 'CET4', '样例释义 083'),
  (1, 89, 'sample_word_084', 'CET4', '样例释义 084'),
  (1, 90, 'sample_word_085', 'CET4', '样例释义 085'),
  (1, 91, 'sample_word_086', 'CET4', '样例释义 086'),
  (1, 92, 'sample_word_087', 'CET4', '样例释义 087'),
  (1, 93, 'sample_word_088', 'CET4', '样例释义 088'),
  (1, 94, 'sample_word_089', 'CET4', '样例释义 089'),
  (1, 95, 'sample_word_090', 'CET4', '样例释义 090'),
  (1, 96, 'sample_word_091', 'CET4', '样例释义 091'),
  (1, 97, 'sample_word_092', 'CET4', '样例释义 092'),
  (1, 98, 'sample_word_093', 'CET4', '样例释义 093'),
  (1, 99, 'sample_word_094', 'CET4', '样例释义 094'),
  (1, 100, 'sample_word_095', 'CET4', '样例释义 095'),
  (1, 101, 'sample_word_096', 'CET4', '样例释义 096'),
  (1, 102, 'sample_word_097', 'CET4', '样例释义 097'),
  (1, 103, 'sample_word_098', 'CET4', '样例释义 098'),
  (1, 104, 'sample_word_099', 'CET4', '样例释义 099'),
  (1, 105, 'sample_word_100', 'CET4', '样例释义 100'),
  (1, 106, 'sample_word_101', 'CET4', '样例释义 101'),
  (1, 107, 'sample_word_102', 'CET4', '样例释义 102'),
  (1, 108, 'sample_word_103', 'CET4', '样例释义 103'),
  (1, 109, 'sample_word_104', 'CET4', '样例释义 104'),
  (1, 110, 'sample_word_105', 'CET4', '样例释义 105'),
  (1, 111, 'sample_word_106', 'CET4', '样例释义 106'),
  (1, 112, 'sample_word_107', 'CET4', '样例释义 107'),
  (1, 113, 'sample_word_108', 'CET4', '样例释义 108'),
  (1, 114, 'sample_word_109', 'CET4', '样例释义 109'),
  (1, 115, 'sample_word_110', 'CET4', '样例释义 110'),
  (1, 116, 'sample_word_111', 'CET4', '样例释义 111'),
  (1, 117, 'sample_word_112', 'CET4', '样例释义 112'),
  (1, 118, 'sample_word_113', 'CET4', '样例释义 113'),
  (1, 119, 'sample_word_114', 'CET4', '样例释义 114'),
  (1, 120, 'sample_word_115', 'CET4', '样例释义 115'),
  (1, 121, 'sample_word_116', 'CET4', '样例释义 116'),
  (1, 122, 'sample_word_117', 'CET4', '样例释义 117'),
  (1, 123, 'sample_word_118', 'CET4', '样例释义 118'),
  (1, 124, 'sample_word_119', 'CET4', '样例释义 119'),
  (1, 125, 'sample_word_120', 'CET4', '样例释义 120'),
  (1, 126, 'sample_word_121', 'CET4', '样例释义 121'),
  (1, 127, 'sample_word_122', 'CET4', '样例释义 122'),
  (1, 128, 'sample_word_123', 'CET4', '样例释义 123'),
  (1, 129, 'sample_word_124', 'CET4', '样例释义 124'),
  (1, 130, 'sample_word_125', 'CET4', '样例释义 125'),
  (1, 131, 'sample_word_126', 'CET4', '样例释义 126'),
  (1, 132, 'sample_word_127', 'CET4', '样例释义 127'),
  (1, 133, 'sample_word_128', 'CET4', '样例释义 128'),
  (1, 134, 'sample_word_129', 'CET4', '样例释义 129'),
  (1, 135, 'sample_word_130', 'CET4', '样例释义 130'),
  (1, 136, 'sample_word_131', 'CET4', '样例释义 131'),
  (1, 137, 'sample_word_132', 'CET4', '样例释义 132'),
  (1, 138, 'sample_word_133', 'CET4', '样例释义 133'),
  (1, 139, 'sample_word_134', 'CET4', '样例释义 134'),
  (1, 140, 'sample_word_135', 'CET4', '样例释义 135'),
  (1, 141, 'sample_word_136', 'CET4', '样例释义 136'),
  (1, 142, 'sample_word_137', 'CET4', '样例释义 137'),
  (1, 143, 'sample_word_138', 'CET4', '样例释义 138'),
  (1, 144, 'sample_word_139', 'CET4', '样例释义 139'),
  (1, 145, 'sample_word_140', 'CET4', '样例释义 140'),
  (1, 146, 'sample_word_141', 'CET4', '样例释义 141'),
  (1, 147, 'sample_word_142', 'CET4', '样例释义 142'),
  (1, 148, 'sample_word_143', 'CET4', '样例释义 143'),
  (1, 149, 'sample_word_144', 'CET4', '样例释义 144'),
  (1, 150, 'sample_word_145', 'CET4', '样例释义 145'),
  (1, 151, 'sample_word_146', 'CET4', '样例释义 146'),
  (1, 152, 'sample_word_147', 'CET4', '样例释义 147'),
  (1, 153, 'sample_word_148', 'CET4', '样例释义 148'),
  (1, 154, 'sample_word_149', 'CET4', '样例释义 149'),
  (1, 155, 'sample_word_150', 'CET4', '样例释义 150'),
  (1, 156, 'sample_word_151', 'CET4', '样例释义 151'),
  (1, 157, 'sample_word_152', 'CET4', '样例释义 152'),
  (1, 158, 'sample_word_153', 'CET4', '样例释义 153'),
  (1, 159, 'sample_word_154', 'CET4', '样例释义 154'),
  (1, 160, 'sample_word_155', 'CET4', '样例释义 155'),
  (1, 161, 'sample_word_156', 'CET4', '样例释义 156'),
  (1, 162, 'sample_word_157', 'CET4', '样例释义 157'),
  (1, 163, 'sample_word_158', 'CET4', '样例释义 158'),
  (1, 164, 'sample_word_159', 'CET4', '样例释义 159'),
  (1, 165, 'sample_word_160', 'CET4', '样例释义 160'),
  (1, 166, 'sample_word_161', 'CET4', '样例释义 161'),
  (1, 167, 'sample_word_162', 'CET4', '样例释义 162'),
  (1, 168, 'sample_word_163', 'CET4', '样例释义 163'),
  (1, 169, 'sample_word_164', 'CET4', '样例释义 164'),
  (1, 170, 'sample_word_165', 'CET4', '样例释义 165'),
  (1, 171, 'sample_word_166', 'CET4', '样例释义 166'),
  (1, 172, 'sample_word_167', 'CET4', '样例释义 167'),
  (1, 173, 'sample_word_168', 'CET4', '样例释义 168'),
  (1, 174, 'sample_word_169', 'CET4', '样例释义 169'),
  (1, 175, 'sample_word_170', 'CET4', '样例释义 170'),
  (1, 176, 'sample_word_171', 'CET4', '样例释义 171'),
  (1, 177, 'sample_word_172', 'CET4', '样例释义 172'),
  (1, 178, 'sample_word_173', 'CET4', '样例释义 173'),
  (1, 179, 'sample_word_174', 'CET4', '样例释义 174'),
  (1, 180, 'sample_word_175', 'CET4', '样例释义 175'),
  (1, 181, 'sample_word_176', 'CET4', '样例释义 176'),
  (1, 182, 'sample_word_177', 'CET4', '样例释义 177'),
  (1, 183, 'sample_word_178', 'CET4', '样例释义 178'),
  (1, 184, 'sample_word_179', 'CET4', '样例释义 179'),
  (1, 185, 'sample_word_180', 'CET4', '样例释义 180'),
  (1, 186, 'sample_word_181', 'CET4', '样例释义 181'),
  (1, 187, 'sample_word_182', 'CET4', '样例释义 182'),
  (1, 188, 'sample_word_183', 'CET4', '样例释义 183'),
  (1, 189, 'sample_word_184', 'CET4', '样例释义 184'),
  (1, 190, 'sample_word_185', 'CET4', '样例释义 185'),
  (1, 191, 'sample_word_186', 'CET4', '样例释义 186'),
  (1, 192, 'sample_word_187', 'CET4', '样例释义 187'),
  (1, 193, 'sample_word_188', 'CET4', '样例释义 188'),
  (1, 194, 'sample_word_189', 'CET4', '样例释义 189'),
  (1, 195, 'sample_word_190', 'CET4', '样例释义 190'),
  (1, 196, 'sample_word_191', 'CET4', '样例释义 191'),
  (1, 197, 'sample_word_192', 'CET4', '样例释义 192'),
  (1, 198, 'sample_word_193', 'CET4', '样例释义 193'),
  (1, 199, 'sample_word_194', 'CET4', '样例释义 194'),
  (1, 200, 'sample_word_195', 'CET4', '样例释义 195'),
  (1, 201, 'sample_word_196', 'CET4', '样例释义 196'),
  (1, 202, 'sample_word_197', 'CET4', '样例释义 197'),
  (1, 203, 'sample_word_198', 'CET4', '样例释义 198'),
  (1, 204, 'sample_word_199', 'CET4', '样例释义 199'),
  (1, 205, 'sample_word_200', 'CET4', '样例释义 200');


INSERT IGNORE INTO sys_user (id, email, nickname, password_hash, email_verified, status)
VALUES (1, 'demo@fsrs.local', 'demo_user', '$2b$10$H0gndZaf.V5Ou593y9OZsOelqcY./nXq.f1bJsBOLmwgdhfO7pxBa', 1, 1);


INSERT IGNORE INTO user_settings (id, user_id, current_wordbook_id)
VALUES (1, 1, 1);


INSERT IGNORE INTO user_word_state (user_id, word_id, status, due_at, last_grade, last_reviewed_at, learned_at)
SELECT 1, dw.word_id, 'REVIEW', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 1 DAY), 3,
       DATE_SUB(UTC_TIMESTAMP(), INTERVAL 2 DAY), DATE_SUB(UTC_TIMESTAMP(), INTERVAL 10 DAY)
FROM dict_word dw WHERE dw.wordbook_id = 1 AND dw.word = 'abandon';

INSERT IGNORE INTO user_word_state (user_id, word_id, status, due_at, last_grade, last_reviewed_at, learned_at)
SELECT 1, dw.word_id, 'REVIEW', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 3 HOUR), 4,
       DATE_SUB(UTC_TIMESTAMP(), INTERVAL 2 DAY), DATE_SUB(UTC_TIMESTAMP(), INTERVAL 8 DAY)
FROM dict_word dw WHERE dw.wordbook_id = 1 AND dw.word = 'benefit';

INSERT IGNORE INTO user_word_state (user_id, word_id, status, due_at, last_grade, last_reviewed_at, learned_at)
SELECT 1, dw.word_id, 'REVIEW', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 10 MINUTE), 2,
       DATE_SUB(UTC_TIMESTAMP(), INTERVAL 1 DAY), DATE_SUB(UTC_TIMESTAMP(), INTERVAL 6 DAY)
FROM dict_word dw WHERE dw.wordbook_id = 1 AND dw.word = 'candidate';


INSERT IGNORE INTO user_word_state (user_id, word_id, status, due_at, last_grade, last_reviewed_at, learned_at)
SELECT 1, dw.word_id, 'REVIEW', DATE_ADD(UTC_TIMESTAMP(), INTERVAL 7 DAY), 3,
       DATE_SUB(UTC_TIMESTAMP(), INTERVAL 1 DAY), DATE_SUB(UTC_TIMESTAMP(), INTERVAL 5 DAY)
FROM dict_word dw WHERE dw.wordbook_id = 1 AND dw.word = 'deliver';


INSERT IGNORE INTO user_word_state (user_id, word_id, status, due_at, last_grade, last_reviewed_at, learned_at)
SELECT 1, dw.word_id, 'LEARNING', DATE_ADD(UTC_TIMESTAMP(), INTERVAL 5 MINUTE), 1,
       UTC_TIMESTAMP(), NULL
FROM dict_word dw WHERE dw.wordbook_id = 1 AND dw.word = 'sample_word_010';

INSERT IGNORE INTO user_word_state (user_id, word_id, status, due_at, last_grade, last_reviewed_at, learned_at)
SELECT 1, dw.word_id, 'LEARNING', DATE_SUB(UTC_TIMESTAMP(), INTERVAL 2 MINUTE), 2,
       DATE_SUB(UTC_TIMESTAMP(), INTERVAL 30 MINUTE), NULL
FROM dict_word dw WHERE dw.wordbook_id = 1 AND dw.word = 'sample_word_011';
