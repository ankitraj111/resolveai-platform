-- ResolveAI Demo Seed Data (FOR LOCAL / DEMO ENVIRONMENTS ONLY)
-- Do NOT present seeded demo records as live production ML metrics.
-- Demo account password (all seeded demo users): Demo@1234

INSERT INTO organizations (id, name, plan, daily_ai_quota)
VALUES
    ('11111111-1111-1111-1111-111111111111', 'Acme Demo Support', 'DEMO', 20),
    ('22222222-2222-2222-2222-222222222222', 'Beta Tenant Org', 'FREE', 100)
ON CONFLICT (id) DO NOTHING;

INSERT INTO users (id, email, password_hash, full_name)
VALUES
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa1', 'demo.admin@resolveai.dev', '$2a$10$DBUJdGPm8/AAyKCcb7SWC.8sxy8SiT.KkeFMQRNRy5KjzPUaNV5pS', 'Demo Support Admin'),
    ('aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa2', 'demo.agent@resolveai.dev', '$2a$10$DBUJdGPm8/AAyKCcb7SWC.8sxy8SiT.KkeFMQRNRy5KjzPUaNV5pS', 'Demo Support Agent'),
    ('bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb1', 'other.tenant@resolveai.dev', '$2a$10$DBUJdGPm8/AAyKCcb7SWC.8sxy8SiT.KkeFMQRNRy5KjzPUaNV5pS', 'Beta Org Admin')
ON CONFLICT (email) DO NOTHING;

INSERT INTO memberships (id, organization_id, user_id, role)
VALUES
    ('cccccccc-cccc-cccc-cccc-ccccccccccc1', '11111111-1111-1111-1111-111111111111', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa1', 'ADMIN'),
    ('cccccccc-cccc-cccc-cccc-ccccccccccc2', '11111111-1111-1111-1111-111111111111', 'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa2', 'AGENT'),
    ('cccccccc-cccc-cccc-cccc-ccccccccccc3', '22222222-2222-2222-2222-222222222222', 'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb1', 'ADMIN')
ON CONFLICT (organization_id, user_id) DO NOTHING;

INSERT INTO customers (id, organization_id, name, email)
VALUES
    ('dddddddd-dddd-dddd-dddd-ddddddddddd1', '11111111-1111-1111-1111-111111111111', 'Priya Sharma', 'priya.sharma@example.com'),
    ('dddddddd-dddd-dddd-dddd-ddddddddddd2', '11111111-1111-1111-1111-111111111111', 'Rohan Verma', 'rohan.verma@example.com'),
    ('dddddddd-dddd-dddd-dddd-ddddddddddd3', '22222222-2222-2222-2222-222222222222', 'Isolated Beta Customer', 'isolated@beta.example.com')
ON CONFLICT (organization_id, email) DO NOTHING;

-- Sample Tickets (Acme Demo Support)
INSERT INTO tickets (
    id, organization_id, customer_id, assigned_user_id,
    title, description, category, priority, status, review_status, analysis_status,
    resolution_note, resolved_at
)
VALUES
    (
        'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee1',
        '11111111-1111-1111-1111-111111111111',
        'dddddddd-dddd-dddd-dddd-ddddddddddd1',
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa2',
        'Payment deducted but order not confirmed',
        'My payment was deducted twice on checkout and I still have not received an order confirmation.',
        'Payment', 'URGENT', 'OPEN', 'NOT_REQUIRED', 'COMPLETED',
        NULL, NULL
    ),
    (
        'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee2',
        '11111111-1111-1111-1111-111111111111',
        'dddddddd-dddd-dddd-dddd-ddddddddddd2',
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa2',
        'Mixed inquiry about invoice and shipping address change',
        'Can you update my delivery street and also clarify why my invoice total looks different?',
        'Order', 'MEDIUM', 'OPEN', 'NEEDS_REVIEW', 'COMPLETED',
        NULL, NULL
    ),
    (
        'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee3',
        '11111111-1111-1111-1111-111111111111',
        'dddddddd-dddd-dddd-dddd-ddddddddddd1',
        'aaaaaaaa-aaaa-aaaa-aaaa-aaaaaaaaaaa1',
        'Duplicate card charge without order number',
        'Amount was debited from my card during checkout without generating an order.',
        'Payment', 'HIGH', 'RESOLVED', 'NOT_REQUIRED', 'COMPLETED',
        'Verified gateway settlement log; confirmed authorization hold reversed automatically within 3 business days.',
        NOW() - INTERVAL '3 days'
    ),
    (
        'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee4',
        '22222222-2222-2222-2222-222222222222',
        'dddddddd-dddd-dddd-dddd-ddddddddddd3',
        'bbbbbbbb-bbbb-bbbb-bbbb-bbbbbbbbbbb1',
        'Tenant isolation verification ticket',
        'This ticket belongs strictly to Beta Tenant Org and must never appear in Acme Demo Support.',
        'Account', 'LOW', 'OPEN', 'NOT_REQUIRED', 'COMPLETED',
        NULL, NULL
    )
ON CONFLICT (id) DO NOTHING;

INSERT INTO ml_predictions (
    id, organization_id, ticket_id, model_name, model_version,
    sentiment, category, category_confidence, predicted_priority, source, metadata
)
VALUES
    (
        'ffffffff-ffff-ffff-ffff-fffffffffff1',
        '11111111-1111-1111-1111-111111111111',
        'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee1',
        'tfidf-logreg-ticket-classifier', 'v1.0.0',
        'NEGATIVE', 'Payment', 0.9120, 'URGENT', 'RULE_BASED',
        '{"demo_seed": true}'::jsonb
    ),
    (
        'ffffffff-ffff-ffff-ffff-fffffffffff2',
        '11111111-1111-1111-1111-111111111111',
        'eeeeeeee-eeee-eeee-eeee-eeeeeeeeeee2',
        'tfidf-logreg-ticket-classifier', 'v1.0.0',
        'NEUTRAL', 'Order', 0.4850, 'MEDIUM', 'RULE_BASED',
        '{"demo_seed": true, "low_confidence_example": true}'::jsonb
    )
ON CONFLICT (id) DO NOTHING;
