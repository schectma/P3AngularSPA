import { ComponentFixture, TestBed } from '@angular/core/testing';

import { ReviewResponse } from '../../../../core/models/review.model';
import { Review } from './review';

describe('Review', () => {
  let fixture: ComponentFixture<Review>;
  const review: ReviewResponse = {
    reviewId: 12,
    authorId: 7,
    reviewerName: 'Alex Reviewer',
    sellerId: 4,
    rating: 4,
    comment: 'Great seller',
    createdAt: '2026-12-30T12:00:00Z',
  };

  beforeEach(async () => {
    await TestBed.configureTestingModule({
      imports: [Review],
    }).compileComponents();

    fixture = TestBed.createComponent(Review);
    fixture.componentRef.setInput('review', review);
  });

  it('renders the review and rating', () => {
    fixture.detectChanges();

    expect(fixture.nativeElement.textContent).toContain('Alex Reviewer');
    expect(fixture.nativeElement.textContent).toContain('Great seller');
    expect(fixture.nativeElement.textContent).toContain('4/5');
  });

  it('only displays delete control when the parent confirms this review belongs to the user', () => {
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('button')).toBeNull();

    fixture.componentRef.setInput('canDelete', true);
    fixture.detectChanges();
    expect(fixture.nativeElement.querySelector('button')?.textContent).toContain('Delete');
  });
});
