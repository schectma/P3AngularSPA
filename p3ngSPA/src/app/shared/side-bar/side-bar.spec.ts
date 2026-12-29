import { TestBed } from '@angular/core/testing';
import { describe, it, expect, beforeEach } from 'vitest';
import { SideBar } from './side-bar';

describe('SideBar', () => {
    beforeEach(async () => {
        await TestBed.configureTestingModule({
            imports: [SideBar],
        }).compileComponents();
    });

    it('should create', () => {
        const fixture = TestBed.createComponent(SideBar);
        expect(fixture.componentInstance).toBeTruthy();
    });
});